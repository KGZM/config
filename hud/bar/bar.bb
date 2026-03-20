#!/usr/bin/env bb
;; bar.bb — status bar daemon for hud
;; Top-edge kitty panel: workspace/window on left, system stats on right.
;; WIP — not yet wired into systemd or paur.

(require '[babashka.classpath :refer [add-classpath]])
(add-classpath (str (System/getenv "HOME") "/.local/lib"))

(ns hud.bar
  (:require [kitty-panel      :as kp]
            [babashka.process :as proc]
            [clojure.string   :as str]
            [cheshire.core    :as json]))

;; ── Theme ────────────────────────────────────────────────────────────────────

(defonce theme (atom {}))

(defn- init-theme []
  (let [c (kp/load-theme)]
    (reset! theme
            (into {} (map (fn [[k v]] [k (kp/hex-ansi v)]) c)))))

(defn- T [k & [default]]
  (get @theme k (if default (kp/hex-ansi default) "")))

(defn- bar-bg []
  (kp/hex-ansi (get (kp/load-theme) :ui/bg-alt "#000000") true))

;; ── System stats ─────────────────────────────────────────────────────────────

(defn- sh [& args]
  (try (str/trim (:out (apply proc/shell {:out :string :continue true} args)))
       (catch Exception _ "")))

(defn- get-vol []
  (or (second (re-find #"(\d+)%" (sh "pactl" "get-sink-volume" "@DEFAULT_SINK@"))) "0"))

(defn- get-bat []
  (let [cap  (sh "cat" "/sys/class/power_supply/BAT0/capacity")
        stat (sh "cat" "/sys/class/power_supply/BAT0/status")
        prefix (case stat "Full" "2" "Charging" "1" "0")]
    (str prefix (format "%03d" (Integer/parseInt cap)))))

(defn- get-temp []
  (try (str (quot (Integer/parseInt (sh "cat" "/sys/class/thermal/thermal_zone0/temp")) 1000))
       (catch Exception _ "??")))

(defn- get-lux []
  (try (let [cur (Double/parseDouble (sh "brightnessctl" "get"))
             mx  (Double/parseDouble (sh "brightnessctl" "max"))]
         (str (int (* 100 (/ cur mx)))))
       (catch Exception _ "0")))

(defn- get-power-mode []
  (case (sh "powerprofilesctl" "get")
    "performance" "11"
    "balanced"    "10"
    "power-saver" "01"
    "10"))

(defn- get-date [] (sh "date" "+%m%d"))
(defn- get-time [] (sh "date" "+%H%M"))

;; ── Scroll state ─────────────────────────────────────────────────────────────

(def scrollmsg "/usr/sbin/scrollmsg")
(defonce scroll-state (atom {:ws "1" :title ""}))

(defn- update-scroll-state! []
  (try
    (let [out (sh scrollmsg "-t" "get_tree")]
      (when (seq out)
        (let [tree (json/parse-string out true)]
          (letfn [(find-focused [node]
                    (if (:focused node)
                      node
                      (some find-focused (concat (:nodes node) (:floating_nodes node)))))]
            (when-let [focused (find-focused tree)]
              (swap! scroll-state assoc :title (:name focused)))))))
    (catch Exception _)))

;; ── Rendering ────────────────────────────────────────────────────────────────

(defn- strip-ansi [s]
  (str/replace s #"\033\[[0-9;]*m" ""))

(defn- segment [label val & [val-color-key]]
  (str (T :syntax/keyword "#ff0000") label
       " "
       (T (or val-color-key :syntax/number) "#ffffff") val))

(declare render)

(defn- install-sigwinch! []
  (try
    (.handle (sun.misc.Signal. "WINCH")
             (reify sun.misc.SignalHandler
               (handle [_ _] (render))))
    (catch Exception _)))

(defn render []
  (let [cols    (kp/term-cols)
        bg      (bar-bg)
        sep     (str " " (T :syntax/comment "#444444") "·" bg " ")
        left    (str " " (segment "zone" (:ws @scroll-state) :syntax/string)
                     sep
                     (segment "prog" (let [t (str/lower-case (:title @scroll-state))]
                                       (if (> (count t) 100) (subs t 0 100) t))
                              :syntax/string))
        right   (str (segment "mode" (get-power-mode)) sep
                     (segment "rads" (get-temp))        sep
                     (segment "flux" (get-lux))         sep
                     (segment "gain" (get-vol))         sep
                     (segment "cell" (get-bat))         sep
                     (segment "slot" (get-date))        sep
                     (segment "tick" (get-time))        " ")
        pad-len (- (dec cols) (count (strip-ansi left)) (count (strip-ansi right)))
        padding (str/join (repeat (max 0 pad-len) " "))]
    (print "\033[H")
    (print (str bg left padding right "\033[K" "\033[0m"))
    (flush)))

;; ── Main ─────────────────────────────────────────────────────────────────────

(defn -main []
  (init-theme)
  (update-scroll-state!)
  (install-sigwinch!)
  (print "\033[?25l") ; hide cursor
  (print "\033[?7l")  ; disable line wrap
  (flush)
  (future
    (try
      (let [p (proc/process [scrollmsg "-m" "-t" "subscribe" "[\"window\",\"workspace\"]"])]
        (with-open [rdr (clojure.java.io/reader (:out p))]
          (doseq [line (line-seq rdr)]
            (let [ev        (try (json/parse-string line true) (catch Exception _ {}))
                  change    (:change ev)
                  container (:container ev)
                  current   (:current ev)]
              (cond
                (and container (contains? #{"focus" "title"} change))
                (swap! scroll-state assoc :title (:name container))
                (and current (= change "focus"))
                (swap! scroll-state assoc :ws (:name current)))
              (render)))))
      (catch Exception _)))
  (loop []
    (render)
    (Thread/sleep 1000)
    (recur)))

(-main)
