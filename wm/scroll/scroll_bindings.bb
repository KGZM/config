#!/usr/bin/env bb
;; scroll_bindings.bb — shared library for scroll WM binding system
;;
;; Namespace: scroll-bindings
;; Classpath: ~/.local/lib  (file: ~/.local/lib/scroll_bindings.bb)
;; Build cp:  wm/scroll/   (file: wm/scroll/scroll_bindings.bb)
;;
;; Provides:
;;   DSL functions (mode, bind, resolve-chord) — for bindings.clj evaluation
;;   compile-keymap — tree → {:modes {name [binding-map ...]}}
;;   read-keymap, mode-bindings, all-bindings — runtime utilities

(ns scroll-bindings
  (:require [clojure.string :as str]
            [clojure.edn    :as edn]))

;; ── Chord resolution ──────────────────────────────────────────────────────────

(defn- resolve-token
  "Convert a single chord token to a key string.
   - string  → pass through unchanged
   - char    → (str ch)   e.g. \\h → \"h\"
   - keyword → (name kw)  e.g. :Mod4 → \"Mod4\"
   - symbol  → (name sym)"
  [x]
  (cond
    (string? x) x
    (char? x)   (str x)
    :else        (name x)))

(defn resolve-chord
  "Convert a chord value to a scroll key string.
   - string  → pass through unchanged
   - char    → (str ch)
   - keyword → (name kw)
   - vector  → join with +, applying resolve-token to each element"
  [chord]
  (if (vector? chord)
    (str/join "+" (map resolve-token chord))
    (resolve-token chord)))

;; ── DSL functions — evaluated when loading bindings.clj ───────────────────────

(defn bind
  "(bind chord desc cmd & opts)
   chord: keyword, vector of keywords, or string
   Returns a binding map."
  [chord desc cmd
   & {:keys [flags shadow exit-on-bind exit-before hidden raw no-emit requires-super repeat]
      :or   {flags [] shadow true exit-on-bind true exit-before false hidden false
             raw false no-emit false requires-super false repeat false}}]
  {:type           :bind
   :key            (resolve-chord chord)
   :desc           desc
   :cmd            cmd
   :opts           {:flags          flags
                    :shadow         shadow
                    :exit-on-bind   exit-on-bind
                    :exit-before    exit-before
                    :hidden         hidden
                    :raw            raw
                    :no-emit        no-emit
                    :requires-super requires-super
                    :repeat         repeat}})

(defn mode
  "(mode chord name? attrs? & children)
   chord: [] for root/default mode, keyword/vector for named modes
   If second arg is a string → explicit mode name
   Otherwise → auto-derive from last token of chord, or 'default' for root
   Optional attrs map (after name) is merged into all child bindings."
  [chord & args]
  (let [flat (if (vector? chord) chord [chord])
        [nm rest1] (if (string? (first args))
                     [(first args) (rest args)]
                     [(if (empty? (remove nil? flat))
                        "default"
                        (resolve-token (last (remove nil? flat)))) args])
        [attrs children] (if (and (map? (first rest1)) (not (contains? (first rest1) :type)))
                           [(first rest1) (rest rest1)]
                           [{} rest1])]
    {:type     :mode
     :key      (resolve-chord chord)
     :name     nm
     :attrs    attrs
     :children (vec children)}))

;; ── Compiler: tree → EDN keymap ───────────────────────────────────────────────

(defn- compile-bind
  "Flatten a :bind node into the EDN binding map format."
  [b]
  (let [opts  (:opts b)
        flags (let [f (:flags opts)]
                (if (or (:repeat opts) (some #{"no-repeat"} f))
                  f
                  (conj f "no-repeat")))]
    {:key            (:key b)
     :desc           (:desc b)
     :cmd            (:cmd b)
     :flags          flags
     :shadow         (:shadow opts)
     :exit-on-bind   (:exit-on-bind opts)
     :exit-before    (:exit-before opts)
     :hidden         (:hidden opts)
     :no-emit        (:no-emit opts)
     :requires-super (:requires-super opts)
     :raw            (:raw opts)}))

(defn- mode-entry-binding
  "Synthesize a binding that enters a child mode from its parent."
  [child-mode parent-is-default?]
  {:key            (:key child-mode)
   :desc           (str "[" (:name child-mode) "]")
   :cmd            (str "mode \"" (:name child-mode) "\"")
   :flags          ["no-repeat"]
   :shadow         (not parent-is-default?)   ; no shadow in default mode
   :exit-on-bind   false
   :hidden         false
   :no-emit        false
   :requires-super false
   :raw            false})

(defn group
  "(group label & children)
   (group label attrs-map & children)
   Purely organizational — transparent to the compiler.
   Children are flattened into the containing mode; label is ignored at compile time.
   Optional attrs map is merged into all child bindings (group wins over bind defaults)."
  [_label & args]
  (let [[attrs children] (if (and (map? (first args)) (not (contains? (first args) :type)))
                           [(first args) (rest args)]
                           [{} args])]
    {:type :group :attrs attrs :children (vec children)}))

(defn compile-keymap
  "Walk the binding tree rooted at root and produce the EDN keymap:
   {:modes {mode-name [binding-map ...]}}

   Binding maps include :no-emit entries (for which-key docs); the conf
   emitter skips them. :group nodes are transparent — their children are
   compiled as if they appeared directly in the enclosing mode."
  [root]
  (let [modes (atom {})]
    (letfn [(process [children bindings-atom is-default prefix inherited-attrs]
              (doseq [child children]
                (condp = (:type child)
                  :bind
                  (swap! bindings-atom conj
                         (merge (assoc (compile-bind child) :prefix prefix) inherited-attrs))

                  :mode
                  (do
                    (swap! bindings-atom conj (assoc (mode-entry-binding child is-default) :prefix prefix))
                    (walk child (conj prefix (:key child))))

                  :group
                  (process (:children child) bindings-atom is-default prefix
                           (merge inherited-attrs (:attrs child)))

                  nil)))
            (walk [node prefix]
              (let [mode-name  (:name node)
                    is-default (= mode-name "default")
                    bindings   (atom [])]
                (process (:children node) bindings is-default prefix (:attrs node {}))
                (swap! modes assoc mode-name @bindings)))]
      (walk root []))
    {:modes @modes}))

;; ── load-bindings — evaluate bindings.clj returning root mode map ─────────────

(defn load-bindings
  "Evaluate bindings.clj in the scroll-bindings namespace (where DSL fns live).
   Returns the root mode map (value of the last form in the file)."
  [path]
  (binding [*ns* (find-ns 'scroll-bindings)]
    (load-file (str path))))

;; ── Runtime utilities — for which-key and palette ─────────────────────────────

(defn read-keymap
  "Read a compiled bindings.edn file."
  [path]
  (edn/read-string (slurp (str path))))

(defn mode-bindings
  "Return the binding list for a named mode, or nil."
  [keymap mode-name]
  (get-in keymap [:modes mode-name]))

(defn all-bindings
  "Return all bindings across all modes, each with an added :mode key."
  [keymap]
  (for [[mode-name bindings] (:modes keymap)
        b bindings]
    (assoc b :mode mode-name)))

;; ── Key display formatting (emacs notation) ───────────────────────────────────

(def ^:private sym-names
  {"Return"       "RET"       "BackSpace"    "Bksp"
   "Delete"       "Del"       "Escape"       "ESC"
   "Tab"          "TAB"       "space"        "SPC"
   "bracketleft"  "["         "bracketright" "]"
   "semicolon"    ";"         "apostrophe"   "'"
   "comma"        ","         "period"       "."
   "slash"        "/"         "backslash"    "\\"
   "minus"        "-"         "equal"        "="
   "grave"        "`"         "Page_Up"      "prior"
   "Page_Down"    "next"      "Home"         "home"
   "End"          "end"       "Insert"       "insert"
   "Print"        "print"
   "XF86AudioMute"          "AudioMute"
   "XF86AudioLowerVolume"   "VolDown"
   "XF86AudioRaiseVolume"   "VolUp"
   "XF86AudioMicMute"       "MicMute"
   "XF86AudioPlay"          "Play"
   "XF86AudioPause"         "Pause"
   "XF86AudioPrev"          "Prev"
   "XF86AudioNext"          "Next"
   "XF86AudioStop"          "Stop"
   "XF86MonBrightnessDown"  "BrightDown"
   "XF86MonBrightnessUp"    "BrightUp"})

(def ^:private shift-glyphs
  {"1" "!" "2" "@" "3" "#" "4" "$" "5" "%"
   "6" "^" "7" "&" "8" "*" "9" "(" "0" ")"
   "-" "_" "=" "+" "[" "{" "]" "}" "\\" "|"
   ";" ":" "'" "\"" "," "<" "." ">" "/" "?" "`" "~"})

(defn- apply-shift [sym]
  (cond
    (and (= (count sym) 1) (Character/isLetter (first sym)))
    [(str/upper-case sym) false]
    (contains? shift-glyphs sym)
    [(shift-glyphs sym) false]
    :else
    [sym true]))

(defn fmt-config-key
  "Convert a scroll config key token to emacs display notation.
   e.g. 'Mod4+space' → 's-SPC', 'Shift+r' → 'R', 'f' → 'f'"
  [raw-key]
  (let [has-super? (or (str/includes? raw-key "$mod+")
                       (str/includes? raw-key "Mod4+"))
        raw-key    (-> raw-key
                       (str/replace "$mod+" "")
                       (str/replace "Mod4+" ""))
        parts      (str/split raw-key #"\+" -1)
        sym        (last parts)
        mods       (set (butlast parts))
        shift?     (contains? mods "Shift")
        ctrl?      (or (contains? mods "Ctrl") (contains? mods "Control"))
        alt?       (or (contains? mods "Alt") (contains? mods "Mod1"))
        super?     (or has-super? (contains? mods "Super"))
        sym-d      (get sym-names sym sym)
        sym-d      (if (and (= (count sym-d) 1) (Character/isLetter (first sym-d)))
                     (str/lower-case sym-d)
                     sym-d)
        [sym-d shift?] (if shift? (apply-shift sym-d) [sym-d false])
        prefix     (str (when super? "s-")
                        (when ctrl?  "C-")
                        (when alt?   "M-")
                        (when shift? "S-"))]
    (str prefix sym-d)))

(defn fmt-ipc-key
  "Format an IPC key event {mask [str...] symbol str} to emacs notation."
  [mask symbol]
  (let [shift?  (some #{"Shift"}   mask)
        ctrl?   (some #{"Control"} mask)
        alt?    (some #{"Mod1"}    mask)
        super?  (some #{"Mod4"}    mask)
        sym     (get sym-names symbol symbol)
        sym     (if (and (= (count sym) 1) (Character/isLetter (first sym)))
                  (str/lower-case sym)
                  sym)
        [sym shift?] (if shift? (apply-shift sym) [sym false])
        prefix  (str (when super? "s-")
                     (when ctrl?  "C-")
                     (when alt?   "M-")
                     (when shift? "S-"))]
    (str prefix sym)))
