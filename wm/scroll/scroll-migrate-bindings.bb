#!/usr/bin/env bb
;; scroll-migrate-bindings.bb — one-shot TOML → bindings.clj converter
;;
;; Usage:
;;   scroll-migrate-bindings <bindings.toml|bindings.d/> > bindings.clj
;;
;; Reads the flat TOML binding list and emits a nested Clojure DSL file.
;; Variables ($mod, $left, etc.) are preserved as strings for manual cleanup.
;; Descriptions default to "" for entries without one in TOML.

(ns scroll.migrate-bindings
  (:require [clojure.string  :as str]
            [clojure.java.io :as io]
            [babashka.fs     :as fs]
            [babashka.process :as proc]
            [cheshire.core   :as json]))

;; ── TOML loading via Python ───────────────────────────────────────────────────

(defn load-toml-bindings
  "Load bindings from a .toml file or directory of .toml files.
   Shells out to Python3 for TOML → JSON conversion."
  [path]
  (let [py-script
        (if (fs/directory? path)
          ;; Directory: merge all *.toml files
          (str "import tomllib, json, glob, sys\n"
               "bindings = []\n"
               "for f in sorted(glob.glob('" (str path) "/*.toml')):\n"
               "    bindings.extend(tomllib.load(open(f,'rb')).get('bindings',[]))\n"
               "print(json.dumps(bindings))\n")
          ;; Single file
          (str "import tomllib, json, sys\n"
               "data = tomllib.load(open('" (str path) "','rb'))\n"
               "print(json.dumps(data.get('bindings',[])))\n"))
        result (proc/shell {:out :string :err :string :continue true}
                           "python3" "-c" py-script)]
    (when-not (zero? (:exit result))
      (binding [*out* *err*]
        (println "error: failed to load TOML:" (:err result)))
      (System/exit 1))
    (json/parse-string (:out result) true)))

;; ── Prefix trie construction ──────────────────────────────────────────────────

(defn split-chord [chord]
  (str/split (str/trim chord) #"\s+" -1))

(defn chord-prefix [chord]
  (let [tokens (split-chord chord)]
    (if (> (count tokens) 1)
      (str/join " " (butlast tokens))
      "")))

(defn chord-last [chord]
  (last (split-chord chord)))

(defn all-mode-prefixes
  "Return the set of all chord prefixes that imply a mode exists."
  [bindings]
  (into #{}
        (for [b bindings
              :let [tokens (split-chord (:chord b))]
              :when (> (count tokens) 1)
              i (range 1 (count tokens))]
          (str/join " " (take i tokens)))))

(defn explicit-mode-names
  "Return map: chord-prefix → explicit mode name (from 'mode \"X\"' commands)."
  [bindings]
  (into {}
        (for [b bindings
              :let [m (re-find #"^mode \"([^\"]+)\"$" (str (:command b)))]
              :when m]
          [(:chord b) (second m)])))

(defn build-tree
  "Build the nested mode tree from a flat binding list.
   Returns the root node: {:type :mode :key [] :name 'default' :children [...]}"
  [bindings]
  (let [mode-prefixes  (all-mode-prefixes bindings)
        explicit-names (explicit-mode-names bindings)
        ;; Add synthesized mode names for implicit prefixes
        all-mode-names (merge
                        (into {} (for [p mode-prefixes
                                       :when (not (contains? explicit-names p))]
                                   [p (chord-last p)]))
                        explicit-names)
        ;; Group all bindings by their parent prefix
        by-parent      (group-by #(chord-prefix (:chord %)) bindings)]

    (letfn [(build-node [prefix mode-name]
              {:type     :mode
               :key      (if (empty? prefix) [] (chord-last prefix))
               :name     (str mode-name)
               :bindings (into []
                               ;; Regular bindings at this level (not mode-entries)
                               (filter #(not (contains? all-mode-names (:chord %)))
                                       (get by-parent prefix [])))
               :children (into []
                               ;; Child modes, sorted by chord for stable output
                               (map #(build-node (:chord %) (get all-mode-names (:chord %)))
                                    (sort-by :chord
                                             (filter #(contains? all-mode-names (:chord %))
                                                     (get by-parent prefix [])))))})]

      (build-node "" "default"))))

;; ── Clojure DSL emitter ───────────────────────────────────────────────────────

(defn escape-str
  "Escape a string for use in a Clojure string literal."
  [s]
  (-> (str s)
      (str/replace "\\" "\\\\")
      (str/replace "\"" "\\\"")))

(defn format-opts
  "Format non-default opts as keyword arguments."
  [b]
  (let [sb (StringBuilder.)]
    ;; flags (default [])
    (when (seq (:flags b []))
      (.append sb (str "\n           :flags " (pr-str (mapv str (:flags b))))))
    ;; shadow (default true)
    (when (false? (:shadow b true))
      (.append sb "\n           :shadow false"))
    ;; exit-on-bind / exitOnBind (default true)
    (let [eob (if (contains? b :exitOnBind)
                (:exitOnBind b)
                (:exit-on-bind b true))]
      (when (false? eob)
        (.append sb "\n           :exit-on-bind false")))
    ;; hidden (default false)
    (when (:hidden b false)
      (.append sb "\n           :hidden true"))
    ;; rawLine / raw (default false)
    (when (or (:rawLine b false) (:raw b false))
      (.append sb "\n           :raw true"))
    ;; noemit / no-emit (default false)
    (when (or (:noemit b false) (:no-emit b false))
      (.append sb "\n           :no-emit true"))
    ;; requireSuper / requires-super (default false)
    (when (or (:requireSuper b false) (:requires-super b false))
      (.append sb "\n           :requires-super true"))
    (str sb)))

(defn emit-bind
  "Emit a (bind ...) form for a binding."
  [b indent]
  (let [pad     (str/join (repeat indent "  "))
        key-str (str "\"" (escape-str (chord-last (:chord b))) "\"")
        desc    (str (:description b "") )
        desc-str (str "\"" (escape-str desc) "\"")
        cmd-str (str "\"" (escape-str (str (:command b ""))) "\"")
        opts    (format-opts b)]
    (str pad "(bind " key-str " " desc-str " " cmd-str opts ")")))

(declare emit-mode)

(defn emit-mode
  "Emit a (mode ...) form with all children."
  [node indent]
  (let [pad      (str/join (repeat indent "  "))
        key-val  (:key node)
        key-str  (if (vector? key-val)
                   "[]"
                   (str "\"" (escape-str (str key-val)) "\""))
        name-str (str "\"" (escape-str (:name node)) "\"")
        children (:children node)
        bindings (:bindings node)
        body     (str/join "\n"
                           (concat
                            (map #(emit-bind % (inc indent)) bindings)
                            (map #(emit-mode % (inc indent)) children)))]
    (str pad "(mode " key-str " " name-str
         (if (empty? body)
           ")"
           (str "\n" body "\n" pad ")")))))

;; ── Entry point ───────────────────────────────────────────────────────────────

(defn -main [& argv]
  (when (< (count argv) 1)
    (binding [*out* *err*]
      (println "Usage: scroll-migrate-bindings <bindings.toml|bindings.d/>"))
    (System/exit 1))

  (let [path     (first argv)
        bindings (load-toml-bindings path)
        tree     (build-tree bindings)]

    (println ";; bindings.clj — Scroll WM key bindings")
    (println ";; Generated by scroll-migrate-bindings from TOML.")
    (println ";;")
    (println ";; Review before use:")
    (println ";;   • Replace string variables with keyword chords where desired")
    (println ";;     e.g. \"$mod+Return\" → [:Mod4 :Return]")
    (println ";;          \"$left\"       → :H  (after (def ← :H) etc.)")
    (println ";;   • Add descriptions to empty \"\" desc fields")
    (println ";;   • Remove this header comment")
    (println)
    (println (emit-mode tree 0))))

(apply -main *command-line-args*)
