#!/usr/bin/env bb
;; kitty-panel-daemon-main.bb — Top bar daemon for kitty-panel
;; Replaces waybar with a terminal-native, theme-aware status line.

(require '[clojure.string :as str]
         '[clojure.edn :as edn]
         '[babashka.process :as proc]
         '[cheshire.core :as json])

;; ── Theme & Colors ───────────────────────────────────────────────────────────

(def theme-edn-path (str (System/getenv "HOME") "/.config/theme.edn"))

(defn- load-theme []
  (try (edn/read-string (slurp theme-edn-path))
       (catch Exception _ {})))

(defn- hex-ansi [h & [bg]]
  (let [s (str h)]
    (if (and (str/starts-with? s "#") (= (count s) 7))
      (let [h  (subs s 1)
            r  (Integer/parseInt (subs h 0 2) 16)
            g  (Integer/parseInt (subs h 2 4) 16)
            bv (Integer/parseInt (subs h 4 6) 16)
            l  (if bg 48 38)]
        (format "\033[%d;2;%d;%d;%dm" l r g bv))
      s)))

(defonce theme (atom {}))

(defn- init-theme []
  (let [c (load-theme)]
    (reset! theme
            (into {} (map (fn [[k v]] [k (hex-ansi v)]) c)))))

(defn- T [k & [default]]
  (get @theme k (if default (hex-ansi default) "")))

(defn- bg [] (hex-ansi (get (load-theme) :ui/bg-alt "#000000") true))
(defn- reset [] "\033[0m")

;; ── System Helpers ───────────────────────────────────────────────────────────

(defn- sh [& args]
  (try (let [res (apply proc/shell {:out :string :continue true} args)]
         (str/trim (:out res)))
       (catch Exception _ "")))

(defn- get-vol []
  (let [out (sh "pactl" "get-sink-volume" "@DEFAULT_SINK@")]
    (or (second (re-find #"(\d+)%" out)) "0")))

(defn- get-bat []
  (let [cap (sh "cat" "/sys/class/power_supply/BAT0/capacity")
        stat (sh "cat" "/sys/class/power_supply/BAT0/status")
        prefix (case stat "Full" "2" "Charging" "1" "0")
        padded-cap (format "%03d" (Integer/parseInt cap))]
    (str prefix padded-cap)))

(defn- get-temp []
  (try (let [t (sh "cat" "/sys/class/thermal/thermal_zone0/temp")]
         (str (quot (Integer/parseInt t) 1000)))
       (catch Exception _ "??")))

(defn- get-lux []
  (try (let [cur (Double/parseDouble (sh "brightnessctl" "get"))
             max (Double/parseDouble (sh "brightnessctl" "max"))]
         (str (int (* 100 (/ cur max)))))
       (catch Exception _ "0")))

(defn- get-power-mode []
  (let [m (sh "powerprofilesctl" "get")]
    (case m "performance" "11" "balanced" "10" "power-saver" "01" "10")))

;; ── Scroll Helpers ───────────────────────────────────────────────────────────

(def scrollmsg "/usr/sbin/scrollmsg")
(defonce scroll-state (atom {:ws "1" :title "underreal"}))

(declare render)

(defn- update-scroll-state! []
  (try
    (let [out (sh scrollmsg "-t" "get_tree")]
      (when-not (empty? out)
        (let [tree (json/parse-string out true)]
          (letfn [(find-focused [node]
                    (if (:focused node)
                      node
                      (some find-focused (concat (:nodes node) (:floating_nodes node)))))]
            (when-let [focused (find-focused tree)]
              (swap! scroll-state assoc :title (:name focused)))))))
    (catch Exception e (println "Update title failed:" (.getMessage e)))))

(defn- get-date [] (sh "date" "+%m%d"))
(defn- get-time [] (sh "date" "+%H%M"))

;; ── Terminal width ────────────────────────────────────────────────────────────

(defn- term-cols []
  (try
    (-> (proc/shell {:out :string :err :string :continue true} "tput" "cols")
        :out str/trim Integer/parseInt)
    (catch Exception _ 80)))

(defn- install-sigwinch! []
  (try
    (.handle (sun.misc.Signal. "WINCH")
             (reify sun.misc.SignalHandler
               (handle [_ _] (render))))
    (catch Exception _)))

;; ── Rendering ────────────────────────────────────────────────────────────────

(defn- strip-ansi [s]
  (str/replace s #"\033\[[0-9;]*m" ""))

(defn- segment [label val & [val-color-key]]
  (str (T :syntax/keyword "#ff0000") label " " (T (or val-color-key :syntax/number) "#ffffff") val))

(defn- render []
  (let [cols (term-cols)
        bar-bg (bg)
        sep-color (T :syntax/comment "#444444")
        sep  (str " " sep-color "·" bar-bg " ")

        ;; Left modules
        left (str " " (segment "zone" (:ws @scroll-state) :syntax/string)
                  sep
                  (segment "prog" (let [t (str/lower-case (:title @scroll-state))]
                                   (if (> (count t) 100) (subs t 0 100) t)) :syntax/string))

        ;; Right modules
        right (str (segment "mode" (get-power-mode)) sep
                   (segment "rads" (get-temp)) sep
                   (segment "flux" (get-lux)) sep
                   (segment "gain" (get-vol)) sep
                   (segment "cell" (get-bat)) sep
                   (segment "slot" (get-date)) sep
                   (segment "tick" (get-time)) " ")

        ;; Spacing
        len-l       (count (strip-ansi left))
        len-r       (count (strip-ansi right))
        ;; We target (cols - 1) to be absolutely sure we don't trigger a wrap
        padding-len (- (dec cols) len-l len-r)
        padding     (str/join (repeat (max 0 padding-len) " "))]

    (print "\033[H") ;; Move to home
    (print (str bar-bg left padding right "\033[K" (reset))) ;; Clear to EOL
    (flush)))

;; ── Main ─────────────────────────────────────────────────────────────────────

(defn -main []
  (init-theme)
  (update-scroll-state!)
  (install-sigwinch!)
  (print "\033[?25l") ;; Hide cursor
  (print "\033[?7l")  ;; Disable line wrap
  (flush)  
  ;; Background thread for scroll events
  (future
    (try
      (let [proc (proc/process [scrollmsg "-m" "-t" "subscribe" "[\"window\",\"workspace\"]"])]
        (with-open [reader (clojure.java.io/reader (:out proc))]
          (doseq [line (line-seq reader)]
            (let [ev (try (json/parse-string line true) (catch Exception _ {}))
                  change    (:change ev)
                  container (:container ev)
                  current   (:current ev)]
              (cond
                (and container (contains? #{"focus" "title"} change))
                (swap! scroll-state assoc :title (:name container))

                (and current (= change "focus"))
                (swap! scroll-state assoc :ws (:name current)))
              (render)))))
      (catch Exception e (println "Scroll sub failed:" (.getMessage e)))))

  ;; Main loop for polling system stats and clock
  (loop []
    (render)
    (Thread/sleep 1000)
    (recur)))

(-main)
