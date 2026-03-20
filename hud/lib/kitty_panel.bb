#!/usr/bin/env bb
;; kitty_panel.bb — shared kitty panel IPC and theme utilities for hud
;;
;; Namespace: kitty-panel
;; Classpath: ~/.local/lib

(ns kitty-panel
  (:require [babashka.process :as proc]
            [clojure.string   :as str]
            [clojure.edn      :as edn]))

;; ── Theme ────────────────────────────────────────────────────────────────────

(def theme-path (str (System/getenv "HOME") "/.config/theme.edn"))

(defn load-theme []
  (try (edn/read-string (slurp theme-path))
       (catch Exception _ {})))

(defn hex-ansi
  "Convert a #rrggbb hex color to an ANSI 24-bit color escape.
   Pass bg=true for background (48), default is foreground (38)."
  [h & [bg]]
  (let [s (str h)]
    (if (and (str/starts-with? s "#") (= (count s) 7))
      (let [h  (subs s 1)
            r  (Integer/parseInt (subs h 0 2) 16)
            g  (Integer/parseInt (subs h 2 4) 16)
            b  (Integer/parseInt (subs h 4 6) 16)
            l  (if bg 48 38)]
        (format "\033[%d;2;%d;%d;%dm" l r g b))
      s)))

(defn osc-bg
  "Set terminal background via OSC 11. Call once at render start."
  [hex]
  (print (str "\033]11;" hex "\007"))
  (flush))

(defn osc-bg-reset
  "Restore terminal background to default via OSC 111."
  []
  (print "\033]111;\007")
  (flush))

;; ── Terminal ─────────────────────────────────────────────────────────────────

(defn term-cols []
  (try
    (-> (proc/shell {:out :string :err :string :continue true} "tput" "cols")
        :out str/trim Integer/parseInt)
    (catch Exception _ 80)))

;; ── Kitty panel IPC ──────────────────────────────────────────────────────────

(defn- kitten-rc [& args]
  (apply proc/shell {:out :string :err :string :continue true}
         "kitten" "@" "resize-os-window" "--self" args))

(defn scroll-top []
  (proc/shell {:out :string :err :string :continue true}
              "kitten" "@" "scroll-window" "start"))

(defn clear-terminal []
  (proc/shell {:out :string :err :string :continue true}
              "kitten" "@" "action" "--self" "clear_terminal" "clear"))

(defn show-indicator []
  (kitten-rc "--action=show"))

(defn expand [lines]
  (kitten-rc "--action=os-panel" "--incremental" (str "lines=" lines) "edge=bottom"))

(defn hide []
  (kitten-rc "--action=hide")
  (kitten-rc "--action=os-panel" "--incremental" "lines=1" "edge=bottom"))
