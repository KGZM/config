#!/usr/bin/env bb
;; Convert doom theme TOML dumps → palettes/*.clj
;; Usage: bb convert-themes.bb <toml-dir> <output-dir>
;;
;; Back-correlates face/terminal hex values against the palette section.
;; Exact matches → keyword refs. Non-matches → hex strings.

(require '[clojure.string :as str]
         '[babashka.fs :as fs])

;; ── TOML parsing ──────────────────────────────────────────────────────────────

(defn parse-toml [text]
  (reduce
    (fn [{:keys [section] :as acc} line]
      (let [line (str/trim line)]
        (cond
          (str/starts-with? line "[")
          (assoc acc :section (-> line (subs 1) (str/replace #"\].*" "") str/trim))

          (str/includes? line " = ")
          (let [[k v] (str/split line #" = " 2)
                k     (str/trim k)
                v     (-> v str/trim (str/replace #"^\"" "") (str/replace #"\"$" ""))]
            (assoc-in acc [:sections section k] v))

          :else acc)))
    {:section "" :sections {}}
    (str/split-lines text)))

;; ── Naming ────────────────────────────────────────────────────────────────────

(defn theme-name
  "doom-laserwave → laserwave. Handle special cases."
  [basename]
  (let [n (str/replace basename #"^doom-" "")]
    (case n
      "1337"   "t1337"
      "dark+"  "dark-plus"
      n)))

(defn ns-name->filename
  "palettes.dark-plus → palettes/dark_plus.clj"
  [ns-str]
  (str (str/replace ns-str "." "/") ".clj"))

(defn ns-sym [theme-name]
  (str "palettes." theme-name))

;; ── Back-correlation ──────────────────────────────────────────────────────────

;; Priority order: named colors beat base* beats fg/bg variants.
;; Build reverse map iterating low-priority first so high-priority overwrites.
(def palette-key-priority
  [:base0 :base1 :base2 :base3 :base4 :base5 :base6 :base7 :base8
   :fg-alt :bg-alt :fg :bg
   :grey :dark-cyan :cyan :violet :magenta :dark-blue :blue
   :teal :green :yellow :orange :red])

(defn build-reverse-palette [palette-map]
  (reduce
    (fn [rev k]
      (if-let [hex (palette-map k)]
        (assoc rev (str/lower-case hex) k)
        rev))
    {}
    palette-key-priority))

(defn correlate
  "Return keyword ref if hex matches palette, else the hex string."
  [hex reverse-palette]
  (or (reverse-palette (str/lower-case hex))
      hex))

;; ── TOML key → our schema key ────────────────────────────────────────────────

(defn toml-key->kw [s]
  (keyword (str/replace s "_" "-")))

;; Fields we want from [faces] → maps to :ui in our schema
(def face-keys
  ["bg" "fg" "bg_alt" "fg_alt"
   "keyword" "builtin" "function" "method" "type" "string" "number"
   "constant" "operator" "variable" "comment" "doc_comment"
   "error" "warning" "success" "match" "link"
   "cursor_bg" "cursor_fg"
   "selection_bg" "selection_fg" "region" "highlight"
   "border_focus" "border_inactive"
   "isearch_fg" "isearch_bg" "search_dim_bg"
   "line_number_fg" "line_number_current_fg"
   "modeline_fg" "modeline_bg" "modeline_fg_alt" "modeline_bg_inactive"
   "vc_added" "vc_modified" "vc_deleted"])

(def terminal-keys
  ["black" "red" "green" "yellow" "blue" "magenta" "cyan" "white"
   "bright_black" "bright_red" "bright_green" "bright_yellow"
   "bright_blue" "bright_magenta" "bright_cyan" "bright_white"])

;; ── CLJ rendering ─────────────────────────────────────────────────────────────

(defn render-val [v]
  (if (keyword? v)
    (str v)
    (str "\"" v "\"")))

(defn render-map-entries [pairs key-width]
  (str/join "\n"
    (for [[k v] pairs :when v]
      (format (str "    %-" key-width "s %s")
              (str k) (render-val v)))))

(defn render-palette [palette reverse-palette]
  ;; Palette values are always hex strings — but palette entries that reference
  ;; other palette entries (grey = base4 etc.) get keyword refs too.
  (render-map-entries
    (for [k palette-key-priority
          :let [hex (get palette k)]
          :when hex]
      [k (correlate hex (dissoc reverse-palette (str/lower-case hex)))])
    14))

(defn render-terminal [terminal-section reverse-palette]
  (render-map-entries
    (for [tk terminal-keys
          :let [hex (get terminal-section tk)]
          :when hex]
      [(toml-key->kw tk) (correlate hex reverse-palette)])
    18))

(defn render-ui [faces-section reverse-palette]
  (render-map-entries
    (for [fk face-keys
          :let [hex (get faces-section fk)]
          :when hex]
      [(toml-key->kw fk) (correlate hex reverse-palette)])
    26))

(defn render-clj [theme-nm palette terminal-section faces-section reverse-palette]
  (let [ns-str  (ns-sym theme-nm)
        desc    (-> theme-nm
                    (str/replace "-" " ")
                    (str/replace #"\b(\w)" #(str/upper-case (second %))))]
    (str "(ns " ns-str ")\n\n"
         "(def theme\n"
         "  {:meta {:name \"" theme-nm "\" :description \"" desc "\"}\n\n"
         "   :palette\n"
         "   {" (str/replace (render-palette palette reverse-palette) #"^\s{4}" "") "\n"
         "    }\n\n"
         "   :terminal\n"
         "   {" (str/replace (render-terminal terminal-section reverse-palette) #"^\s{4}" "") "\n"
         "    }\n\n"
         "   :ui\n"
         "   {" (str/replace (render-ui faces-section reverse-palette) #"^\s{4}" "") "\n"
         "    }})\n")))

;; ── Main ──────────────────────────────────────────────────────────────────────

(let [[toml-dir out-dir] *command-line-args*]
  (when-not (and toml-dir out-dir)
    (println "Usage: bb convert-themes.bb <toml-dir> <output-dir>")
    (System/exit 1))

  (fs/create-dirs out-dir)

  (doseq [toml-file (fs/glob toml-dir "doom-*.toml")]
    (let [basename  (str/replace (fs/file-name toml-file) #"\.toml$" "")
          theme-nm  (theme-name basename)
          parsed    (parse-toml (slurp (str toml-file)))
          sections  (:sections parsed)
          palette-raw  (get sections "palette" {})
          terminal-raw (get sections "terminal" {})
          faces-raw    (get sections "faces" {})
          ;; Build palette as keyword map
          palette   (into {} (for [[k v] palette-raw] [(toml-key->kw k) v]))
          rev       (build-reverse-palette palette)
          clj-text  (render-clj theme-nm palette terminal-raw faces-raw rev)
          out-file  (str out-dir "/" (str/replace theme-nm "-" "_") ".clj")]
      (spit out-file clj-text)
      (println (str "  wrote " out-file)))))
