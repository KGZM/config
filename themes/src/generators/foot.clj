(ns generators.foot
  (:require [clojure.string :as str]))

(def ^:private ansi-colors
  [:foot/black   :foot/red   :foot/green   :foot/yellow
   :foot/blue    :foot/magenta :foot/cyan  :foot/white])

(def ^:private bright-colors
  [:foot/bright-black   :foot/bright-red   :foot/bright-green   :foot/bright-yellow
   :foot/bright-blue    :foot/bright-magenta :foot/bright-cyan  :foot/bright-white])

(defn- hex [cm k]
  (str/replace (cm k) #"^#" ""))

(defn generate [theme-name cm]
  (str "# Generated from " theme-name " — do not edit\n\n"
       "[main]\n"
       "font=" (cm :foot/font-family) ":size=" (cm :foot/font-size) ":style=" (cm :foot/font-weight) "\n"
       "font-bold=" (cm :foot/font-family) ":size=" (cm :foot/font-size) ":style=Regular\n"
       "font-italic=" (cm :foot/font-family) ":size=" (cm :foot/font-size) ":style=" (cm :foot/font-weight) " Italic\n"
       "font-bold-italic=" (cm :foot/font-family) ":size=" (cm :foot/font-size) ":style=Italic\n"
       "\n"
       "[colors]\n"
       "background=" (hex cm :foot/background) "\n"
       "foreground=" (hex cm :foot/foreground) "\n"
       "\n"
       (str/join "\n"
                 (map-indexed (fn [i k] (str "regular" i "=" (hex cm k))) ansi-colors))
       "\n\n"
       (str/join "\n"
                 (map-indexed (fn [i k] (str "bright" i "=" (hex cm k))) bright-colors))
       "\n"))
