#!/usr/bin/env bb
;; which-key.bb — which-key panel for scroll WM
;;
;; Runs inside a persistent kitty panel (allow_remote_control=yes).
;; Subscribes to scroll IPC for mode changes; controls panel visibility via kitty-panel.

(require '[babashka.classpath :refer [add-classpath]])
(add-classpath (str (System/getenv "HOME") "/.local/lib"))

(ns hud.which-key
  (:require [kitty-panel       :as kp]
            [scroll-bindings   :as b]
            [babashka.process  :as proc]
            [babashka.fs       :as fs]
            [clojure.string    :as str]
            [clojure.java.io   :as io]
            [clojure.edn       :as edn]
            [cheshire.core     :as json]))

;; ── Config ───────────────────────────────────────────────────────────────────

(def edn-path   (str (System/getenv "HOME") "/.config/scroll/bindings.edn"))
(def show-delay 1000) ; ms before panel expands for a new mode

;; ── State ────────────────────────────────────────────────────────────────────

(def ^:private keymap        (atom nil))
(def ^:private current-mode  (atom nil))
(def ^:private panel-visible (atom :hidden)) ; :hidden | :indicator | :expanded
(def ^:private show-future   (atom nil))

;; ── Theme / colors ───────────────────────────────────────────────────────────

(def ^:private colors (atom {}))

(defn- init-colors []
  (let [c (kp/load-theme)
        h #(kp/hex-ansi (get c %1 %2))]
    (reset! colors
            {:bg-hex (get c :ui/bg-alt "#000000")
             :reset  "\033[0m"
             :bold   "\033[1m"
             :dim    "\033[2m"
             :key    (h :syntax/constant    "#a9a1e1")
             :op     (h :syntax/operator    "#51afef")
             :desc   (h :syntax/doc-comment "#83898d")
             :hdr    (h :syntax/type        "#ECBE7B")
             :sep    (h :ui/border-inactive "#3f444a")
             :err    (h :ui/error           "#ff6c6b")
             :ipc    (h :syntax/comment     "#5699AF")})))

(defn- C [k] (get @colors k ""))

;; ── Rendering ────────────────────────────────────────────────────────────────

(defn- build-display
  "Build display list [{:key str :text str :style :ok/:missing/:ipc}] for mode."
  [mode-name ipc-bindings]
  (let [edn-bindings (filter #(and (not (:hidden %))
                                   (not= (str/lower-case (str (:key %))) "escape"))
                             (b/mode-bindings @keymap mode-name))]
    (if (nil? ipc-bindings)
      (mapv (fn [b]
              {:key  (b/fmt-config-key (:key b))
               :text (or (not-empty (:desc b)) (:cmd b))
               :style :ok})
            edn-bindings)
      (let [display (mapv (fn [b]
                            (let [dk (b/fmt-config-key (:key b))
                                  found? (some #(or (= (:key %) dk)
                                                    (= (:key %) (str/replace dk #"^s-" "")))
                                               ipc-bindings)]
                              {:key   dk
                               :text  (or (not-empty (:desc b)) (:cmd b))
                               :style (if found? :ok :missing)}))
                          edn-bindings)
            edn-keys (into #{} (map :key display))
            ipc-only (for [ib ipc-bindings
                           :when (not (some #(or (= % (:key ib))
                                                 (= % (str/replace (:key ib) #"^s-" "")))
                                            edn-keys))
                           :when (not (contains? edn-keys (:key ib)))
                           :when (not= (str/lower-case (:key ib)) "esc")]
                       {:key (:key ib) :text (:cmd ib) :style :ipc})]
        (into display ipc-only)))))

(defn- mode-trail
  "Return [ancestor... mode-name] skipping default."
  [keymap mode-name]
  (let [parent (into {}
                 (for [[mn bindings] (:modes keymap)
                       b             bindings
                       :let [[_ target] (re-find #"^mode \"([^\"]+)\"$" (:cmd b ""))]
                       :when target]
                   [target mn]))]
    (loop [m mode-name trail []]
      (let [p (get parent m)]
        (cond
          (nil? p)        (vec (cons m trail))
          (= p "default") (vec (cons m trail))
          :else           (recur p (cons m trail)))))))

(defn render
  "Render the which-key panel for mode-name."
  [mode-name ipc-bindings]
  (reset! current-mode mode-name)
  (let [display   (build-display mode-name ipc-bindings)
        cols      (kp/term-cols)
        trail     (mode-trail @keymap mode-name)
        bar-plain (str " " (str/join " › " trail) " ")
        bar-color (str/join (str " " (C :sep) "›" (C :reset) (C :bg) (C :bold) (C :hdr) " ") trail)
        padding   (str/join (repeat (max 0 (- cols (count bar-plain) 2)) "─"))]
    (kp/osc-bg (C :bg-hex))
    (kp/clear-terminal)
    (print "\033[H")
    (println (str (C :sep) "─" (C :reset) (C :bold) (C :hdr) " " bar-color " "
                  (C :reset) (C :sep) "─" padding (C :reset)))
    (when (seq display)
      (let [key-w   (apply max (map #(count (:key %)) display))
            cmd-w   (min 35 (apply max (map #(count (:text %)) display)))
            cell-w  (+ key-w 3 cmd-w 2)
            per-row (max 1 (quot cols cell-w))]
        (doseq [row (partition-all per-row display)]
          (println
           (str " "
                (str/join "  "
                          (map (fn [{:keys [key text style]}]
                                 (let [[kc dc] (case style
                                                 :missing [(C :err) (str (C :err) (C :dim))]
                                                 :ipc     [(C :ipc) (str (C :ipc) (C :dim))]
                                                 [(C :key) (C :desc)])]
                                   (format (str "%s%-" key-w "s%s :%s %s%-" cmd-w "s%s")
                                           kc key (C :reset)
                                           (C :op)
                                           dc (subs text 0 (min cmd-w (count text))) (C :reset))))
                               row)))))))
    (flush)))

;; ── Panel visibility ─────────────────────────────────────────────────────────

(defn- panel-hide []
  (reset! panel-visible :hidden)
  (kp/osc-bg-reset)
  (kp/hide))

;; ── Delayed show ─────────────────────────────────────────────────────────────

(defn cancel-show []
  (when-let [f @show-future]
    (future-cancel f)
    (reset! show-future nil)))

(defn schedule-show [mode-name]
  (cancel-show)
  (if (= @panel-visible :expanded)
    (do (render mode-name nil)
        (kp/scroll-top))
    (do (render mode-name nil)
        (when (= @panel-visible :hidden)
          (reset! panel-visible :indicator)
          (kp/show-indicator))
        (kp/scroll-top)
        (reset! show-future
                (future
                  (Thread/sleep show-delay)
                  (reset! panel-visible :expanded)
                  (kp/expand 6)
                  (kp/scroll-top))))))

;; ── Scroll IPC ───────────────────────────────────────────────────────────────

(defn- query-current-mode []
  (try
    (-> (proc/shell {:out :string :continue true}
                    "scrollmsg" "-t" "get_binding_state")
        :out
        (json/parse-string true)
        :name
        (or "default"))
    (catch Exception _ "default")))

;; ── Signal handler ────────────────────────────────────────────────────────────

(defn- install-sigwinch []
  (try
    (.handle (sun.misc.Signal. "WINCH")
             (reify sun.misc.SignalHandler
               (handle [_ _]
                 (when-let [m @current-mode]
                   (when (not= m "default")
                     (render m nil)
                     (kp/scroll-top))))))
    (catch Exception _)))

;; ── Main loop ─────────────────────────────────────────────────────────────────

(defn- load-keymap! []
  (when-not (fs/exists? edn-path)
    (binding [*out* *err*]
      (println (str "error: " edn-path " not found")))
    (System/exit 1))
  (reset! keymap (b/read-keymap edn-path)))

(defn- run-panel []
  (print "\033[?25l") ; hide cursor
  (flush)
  (init-colors)
  (install-sigwinch)
  (load-keymap!)
  (loop []
    (try
      (let [sub-proc (proc/process
                      ["scrollmsg" "-t" "subscribe" "-m" "[\"mode\"]"]
                      {:out :stream :err :string})]
        (let [cur (query-current-mode)]
          (if (= cur "default")
            (do (cancel-show) (panel-hide))
            (schedule-show cur)))
        (with-open [rdr (io/reader (:out sub-proc))]
          (doseq [line (line-seq rdr)]
            (when-let [line (str/trim line)]
              (when (not-empty line)
                (try
                  (let [event (json/parse-string line true)
                        mode  (or (:change event) "default")]
                    (if (= mode "default")
                      (do (cancel-show) (panel-hide))
                      (schedule-show mode)))
                  (catch Exception _)))))))
      (catch Exception _))
    (Thread/sleep 200)
    (recur)))

(defn- run-render [mode-name]
  (init-colors)
  (load-keymap!)
  (render mode-name nil)
  (flush))

(let [[arg] *command-line-args*]
  (if arg
    (run-render arg)
    (run-panel)))
