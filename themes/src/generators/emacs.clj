(ns generators.emacs
  (:require [clojure.string :as str]))

;; ── S-expression renderer ─────────────────────────────────────────────────────

(defn- sexp-str
  ([form] (sexp-str form 0))
  ([form indent]
   (cond
     (and (seq? form)
          (= 'quote (first form))
          (= 2 (count form)))
     (str "'" (sexp-str (second form) (inc indent)))

     (nil? form)     "nil"
     (string? form)  (pr-str form)
     (symbol? form)  (str form)
     (keyword? form) (str form)
     (boolean? form) (if form "t" "nil")
     (number? form)  (str form)

     (seq? form)
     (let [parts  (map #(sexp-str % (inc indent)) form)
           inline (str "(" (str/join " " parts) ")")]
       (if (<= (count inline) (- 80 indent))
         inline
         (let [pad (apply str (repeat (inc indent) " "))]
           (str "("
                (first parts)
                (str/join "" (map #(str "\n" pad %) (rest parts)))
                ")"))))

     :else (pr-str form))))

;; ── Doom color defs ───────────────────────────────────────────────────────────

(def ^:private color-var-order
  [:bg :bg-alt
   :base0 :base1 :base2 :base3 :base4 :base5 :base6 :base7 :base8
   :fg-alt :fg
   :grey :red :orange :green :teal :yellow :blue :dark-blue
   :magenta :violet :cyan :dark-cyan
   :highlight :vertical-bar :selection
   :builtin :comments :doc-comments
   :constants :functions :keywords :methods :operators :type :strings
   :variables :numbers :region
   :error :warning :success
   :vc-modified :vc-added :vc-deleted
   :modeline-fg :modeline-bg :modeline-fg-alt :modeline-bg-inactive])

(defn- build-color-defs [cm]
  (apply list
         (map (fn [k]
                (list (symbol (name k))
                      (list 'quote (list (cm (keyword "emacs" (name k))) nil nil))))
              color-var-order)))

;; ── Face overrides ────────────────────────────────────────────────────────────
;;
;; face-styles — ordered registry of non-color structural properties.
;; Keys: :&override (use the (face &override) form), :bold, :inherit <symbol>.
;; Colour values all come from the :emacs.face.<name>/<prop> slots in the color map.
;;
;; Order here controls the order in the generated file.

(def ^:private face-styles
  [["mode-line"                         {}]
   ["mode-line-inactive"                {}]
   ["mode-line-emphasis"                {}]
   ;; doom-modeline
   ["doom-modeline-bar"                 {}]
   ["doom-modeline-buffer-file"         {:bold true :inherit 'mode-line-emphasis}]
   ["doom-modeline-buffer-path"         {:bold true :inherit 'mode-line-emphasis}]
   ["doom-modeline-buffer-project-root" {:inherit 'mode-line-emphasis}]
   ["doom-modeline-project-dir"         {:bold true :inherit 'mode-line-emphasis}]
   ["doom-modeline-project-parent-dir"  {:inherit 'mode-line-emphasis}]
   ["doom-modeline-persp-name"          {:bold true :inherit 'mode-line-emphasis}]
   ["doom-modeline-buffer-minor-mode"   {:inherit 'mode-line-emphasis}]
   ["doom-modeline-buffer-modified"     {:bold true}]
   ["doom-modeline-info"                {}]
   ["doom-modeline-warning"             {}]
   ["doom-modeline-urgent"              {}]
   ["doom-modeline-lsp-success"         {:bold true}]
   ["doom-modeline-evil-normal-state"   {}]
   ["doom-modeline-evil-insert-state"   {}]
   ["doom-modeline-evil-visual-state"   {}]
   ["doom-modeline-evil-replace-state"  {}]
   ["doom-modeline-evil-operator-state" {}]
   ["doom-modeline-evil-emacs-state"    {}]
   ;; Line numbers
   ["line-number"              {:&override true}]
   ["line-number-current-line" {:&override true :bold true}]
   ;; Search / highlight
   ["lazy-highlight"           {}]
   ["hl-line"                  {}]
   ;; Org
   ["org-block"            {:&override true}]
   ["org-block-begin-line" {:&override true}]
   ["org-hide"             {}]
   ;; Completion
   ["company-box-background" {}]
   ;; Markdown
   ["markdown-link-face"   {}]
   ["markdown-italic-face" {:inherit 'italic}]
   ["markdown-bold-face"   {:inherit 'bold}]])

(defn- face-color-slots
  "Extract :emacs.face.<name>/<prop> entries from cm and group by face name.
  Returns {\"face-name\" {\"prop\" \"#hex\"}}"
  [cm]
  (reduce (fn [acc k]
            (let [ns (namespace k)]
              (if (and ns (str/starts-with? ns "emacs.face."))
                (assoc-in acc [(subs ns (count "emacs.face.")) (name k)] (cm k))
                acc)))
          {}
          (keys cm)))

(defn- build-face-spec [face-name colors styles]
  (let [face-sym  (if (:&override styles)
                    (list (symbol face-name) '&override)
                    (symbol face-name))
        color-kvs (mapcat (fn [prop]
                            (when-let [v (get colors prop)]
                              [(keyword prop) v]))
                          ["background" "foreground" "distant-foreground"])
        style-kvs (mapcat (fn [[k v]]
                            (case k
                              :&override nil
                              :bold      [:bold (if v (symbol "t") nil)]
                              :inherit   [:inherit (list 'quote v)]
                              [k v]))
                          (dissoc styles :&override))]
    (apply list face-sym (concat color-kvs style-kvs))))

(defn- build-face-overrides [cm]
  (let [slots (face-color-slots cm)]
    (apply list
           (map (fn [[face-name styles]]
                  (build-face-spec face-name
                                   (get slots face-name {})
                                   styles))
                face-styles))))

;; ── Generator ─────────────────────────────────────────────────────────────────

(defn theme-sym [theme-name cm]
  (let [hash (-> (pr-str (into (sorted-map) cm))
                 .hashCode
                 Math/abs
                 (Integer/toString 16)
                 (subs 0 4))]
    (str "theme-" theme-name "-" hash)))

(defn generate [theme-name cm]
  (let [sym            (theme-sym theme-name cm)
        color-defs     (build-color-defs cm)
        face-overrides (build-face-overrides cm)]
    (str ";;; " sym "-theme.el --- generated -*- lexical-binding: t; no-byte-compile: t; -*-\n"
         ";;; Code:\n\n"
         "(require 'doom-themes)\n\n"
         "(def-doom-theme " sym "\n"
         "  " (pr-str (str "Generated from " theme-name " — do not edit")) "\n\n"
         "  ;; name       default   256    16\n"
         "  " (sexp-str color-defs 2) "\n\n\n"
         "  ;; face overrides\n"
         "  " (sexp-str face-overrides 2) ")\n\n"
         ";;; " sym "-theme.el ends here\n")))

(defn generate-current-theme [theme-name cm]
  (let [sym (theme-sym theme-name cm)]
    (str ";; generated — do not edit\n"
         "(load-theme '" sym " t)\n")))
