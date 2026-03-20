#!/usr/bin/env bb
;; palette.bb — fzf command palette for scroll WM
;;
;; Reads bindings.edn for descriptions + live IPC bindings; presents in fzf.
;; Usage: hud-palette [--list]

(require '[babashka.classpath :refer [add-classpath]])
(add-classpath (str (System/getenv "HOME") "/.local/lib"))

(ns hud.palette
  (:require [kitty-panel      :as kp]
            [scroll-bindings  :as b]
            [babashka.process :as proc]
            [babashka.fs      :as fs]
            [cheshire.core    :as json]
            [clojure.string   :as str]))

;; ── Config ───────────────────────────────────────────────────────────────────

(def edn-path (str (System/getenv "HOME") "/.config/scroll/bindings.edn"))

;; ── Theme ─────────────────────────────────────────────────────────────────────

(defn- fzf-colors [theme]
  (let [c #(get theme %1 %2)]
    (str/join ","
              [(str "fg:"      (c :fzf/fg       "#bbc2cf"))
               (str "bg:"      (c :fzf/bg       "#282c34"))
               (str "hl:"      (c :fzf/hl       "#da8548"))
               (str "fg+:"     (c :fzf/fg+      "#bbc2cf"))
               (str "bg+:"     (c :fzf/bg+      "#23272e"))
               (str "hl+:"     (c :fzf/hl+      "#51afef"))
               (str "info:"    (c :fzf/info     "#5699AF"))
               (str "prompt:"  (c :fzf/prompt   "#51afef"))
               (str "pointer:" (c :fzf/pointer  "#51afef"))
               (str "marker:"  (c :fzf/marker   "#98be65"))
               (str "spinner:" (c :fzf/spinner  "#ECBE7B"))
               (str "header:"  (c :fzf/header   "#5699AF"))
               (str "border:"  (c :fzf/border   "#3f444a"))])))

;; ── IPC live bindings ─────────────────────────────────────────────────────────

(defn- get-live-bindings []
  (try
    (let [raw (-> (proc/shell {:out :string :err :string :continue true}
                              "scrollmsg" "-t" "get_bindings")
                  :out)
          data (json/parse-string raw true)]
      (->> (:bindings data)
           (filter #(= (:input_type %) "keyboard"))
           (map (fn [bnd]
                  {:key (b/fmt-ipc-key (:event_state_mask bnd []) (:symbol bnd ""))
                   :cmd (:command bnd "")}))))
    (catch Exception _ [])))

;; ── Entry list construction ───────────────────────────────────────────────────

(defn- strip-exit-suffix [s]
  (str/replace s #"\s*;\s*mode\s+(?:default|\"default\")\s*$" ""))

(defn- format-desc [b]
  (let [desc (:desc b "")
        cmd  (:cmd b "")
        text (if (not-empty desc) desc (strip-exit-suffix cmd))]
    (if-let [[_ mn] (re-find #"^mode \"([^\"]+)\"$" text)]
      (str "[" mn "]")
      text)))

(defn get-entries
  "Return list of {:chord-display str :mode str :desc str :cmd str} for all bindings."
  [keymap]
  (let [live       (get-live-bindings)
        live-cmds  (into #{} (map :cmd live))
        edn-entries
        (for [b   (b/all-bindings keymap)
              :when (not (:hidden b))]
          {:chord-display (str/join " " (map b/fmt-config-key (conj (:prefix b) (:key b))))
           :mode          (:mode b)
           :desc          (format-desc b)
           :cmd           (:cmd b)})
        edn-cmds (into #{} (map :cmd edn-entries))
        ipc-only
        (for [ib  live
              :when (not (contains? edn-cmds (:cmd ib)))
              :when (not (re-find #"^mode \"" (:cmd ib)))]
          {:chord-display (:key ib)
           :mode          "default"
           :desc          (strip-exit-suffix (:cmd ib))
           :cmd           (:cmd ib)})]
    (concat edn-entries ipc-only)))

;; ── Main ─────────────────────────────────────────────────────────────────────

(defn -main [& argv]
  (when-not (fs/exists? edn-path)
    (binding [*out* *err*]
      (println (str "error: " edn-path " not found")))
    (System/exit 1))

  (let [keymap  (b/read-keymap edn-path)
        entries (get-entries keymap)]

    (when (empty? entries)
      (binding [*out* *err*] (println "error: no bindings found"))
      (System/exit 1))

    (when (some #{"--list"} argv)
      (doseq [{:keys [chord-display mode desc cmd]} entries]
        (println (str chord-display "\t" mode "\t" desc "\t" cmd)))
      (System/exit 0))

    (let [chord-w (apply max (map #(count (:chord-display %)) entries))
          mode-w  (apply max (map #(count (:mode %)) entries))
          desc-w  (min 40 (apply max (map #(count (:desc %)) entries)))
          theme   (kp/load-theme)
          fzf-input
          (str/join "\n"
                    (map (fn [{:keys [chord-display mode desc cmd]}]
                           (format (str "%-" chord-w "s\t%-" mode-w "s\t%-" desc-w "s\t%s")
                                   chord-display
                                   mode
                                   desc
                                   (str/replace cmd "\t" " ")))
                         entries))
          result
          (proc/shell {:in  fzf-input
                       :out :string
                       :err :string
                       :continue true}
                      "fzf"
                      "--delimiter=\t"
                      "--with-nth=1,2,3"
                      "--nth=1,2,3"
                      "--layout=reverse"
                      "--border=top"
                      "--border-label= hud-palette "
                      "--border-label-pos=2"
                      "--info=hidden"
                      "--no-separator"
                      "--gap=0"
                      "--exact"
                      "--no-sort"
                      (str "--color=" (fzf-colors theme)))]

      (when (zero? (:exit result))
        (let [line   (str/trim (:out result))
              fields (str/split line #"\t")]
          (when (>= (count fields) 4)
            (let [cmd         (str/trim (last fields))
                  output-file (System/getenv "SCROLL_PALETTE_OUTPUT")]
              (if (not-empty output-file)
                (spit output-file cmd)
                (proc/shell "scrollmsg" cmd)))))))))

(apply -main *command-line-args*)
