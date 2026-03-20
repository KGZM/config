#!/usr/bin/env bb
;; kitty-panel-daemon-clock.bb — a simple one-line clock daemon for the kitty panel

(require '[clojure.string :as str])
(require '[babashka.process :as proc])

;; --- Theme Support ---

(def theme-edn-path (str (System/getenv "HOME") "/.config/theme.edn"))

(defn- load-theme []
  (try (clojure.edn/read-string (slurp theme-edn-path))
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

(defonce colors (atom {}))

(defn- init-colors []
  (let [faces (load-theme)
        c     #(get faces (keyword (str/replace %1 "_" "-")) %2)]
    (reset! colors
            {:reset  "\033[0m"
             :bold   "\033[1m"
             :bg     (hex-ansi (c "bg" "#000000") true)
             :fg     (hex-ansi (c "fg" "#ffffff"))
             :hdr    (hex-ansi (c "type" "#ECBE7B"))
             :sep    (hex-ansi (c "border_inactive" "#3f444a"))
             :clock  (hex-ansi (c "constant" "#a9a1e1"))})))

(defn- C [k] (get @colors k ""))

;; --- Rendering ---

(defn- term-cols []
  (try
    (-> (proc/shell {:out :string :err :string :continue true} "tput" "cols")
        :out str/trim Integer/parseInt)
    (catch Exception _ 80)))

(defn- render-clock []
  (let [now     (java.time.LocalTime/now)
        time-str (.format now (java.time.format.DateTimeFormatter/ofPattern "HH:mm:ss"))
        date-str (.format (java.time.LocalDate/now) (java.time.format.DateTimeFormatter/ofPattern "yyyy-MM-dd"))
        cols    (term-cols)
        content (str (C :hdr) " [" (C :clock) time-str (C :hdr) "] " (C :sep) "──" (C :reset) " " date-str)
        plain   (str " [" time-str "] ── " date-str)
        padding (str/join (repeat (max 0 (- cols (count plain) 4)) " "))]
    (print "\033[H\033[K") ;; Move to home and clear line
    (print (str (C :bg) content padding (C :reset)))
    (flush)))

;; --- Main Loop ---

(defn -main []
  (init-colors)
  (print "\033[?25l") ;; Hide cursor
  (flush)
  (loop []
    (render-clock)
    (Thread/sleep 1000)
    (recur)))

(-main)
