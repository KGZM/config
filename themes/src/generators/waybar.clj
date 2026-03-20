(ns generators.waybar
  (:require [clojure.string :as str]))

;; CSS blocks as data.
;; Each entry: {:selector string :props [[css-prop value] ...]}
;; Value is a cm-keyword (looked up) or a string (literal).
(def ^:private blocks
  [{:selector "window#waybar"
    :props [[:background-color :waybar/bg-alt]
            [:color            :waybar/fg]]}

   {:selector "#workspaces button"
    :props [[:background-color "transparent"]
            [:color            :waybar/constant]
            [:padding          "0 8px"]
            [:border-radius    "0"]
            [:box-shadow       "none"]
            [:min-height       "0"]]}

   {:selector "#workspaces button:hover"
    :props [[:background-color "transparent"]
            [:box-shadow       "none"]]}

   {:selector "#custom-sep"
    :props [[:color   :waybar/dim-fg]
            [:padding "0 2px"]]}

   {:selector "#window"
    :props [[:color   :waybar/string]
            [:padding "0 8px"]]}

   {:selector "#tray"
    :props [[:padding "0 4px"]]}

   {:selector "#power-profiles-daemon"
    :props [[:color   :waybar/constant]
            [:padding "0 8px 0 0"]]}

   {:selector "#power-profiles-daemon.power-saver"
    :props [[:color :waybar/number]]}

   {:selector "#temperature,\n#backlight,\n#pulseaudio,\n#battery"
    :props [[:color   :waybar/number]
            [:padding "0 4px 0 2px"]]}

   {:selector "#battery.warning"  :props [[:color :waybar/warning]]}
   {:selector "#battery.critical" :props [[:color :waybar/error]]}
   {:selector "#battery.charging" :props [[:color :waybar/success]]}

   {:selector (str "#custom-sep.temp,\n#custom-sep.lux,\n#custom-sep.vol,\n"
                   "#custom-sep.bat,\n#custom-sep.date,\n#custom-sep.time")
    :props [[:color   :waybar/dim-fg]
            [:padding "0 2px"]]}

   {:selector (str "#custom-label.workspace,\n#custom-label.window,\n#custom-label.cpu,\n"
                   "#custom-label.temp,\n#custom-label.lux,\n#custom-label.vol,\n"
                   "#custom-label.bat,\n#custom-label.date,\n#custom-label.time,\n.label")
    :props [[:color   :waybar/keyword]
            [:padding "0 0 0 8px"]]}

   {:selector ".value"
    :props [[:color :waybar/number]]}

   {:selector "#clock.date,\n#clock.time"
    :props [[:color   :waybar/number]
            [:padding "0 4px 0 2px"]]}])

(defn- render-value [cm v]
  (if (keyword? v) (cm v) v))

(defn- render-block [cm {:keys [selector props]}]
  (str selector " {\n"
       (str/join "\n"
                 (map (fn [[prop v]]
                        (str "    " (name prop) ": " (render-value cm v) ";"))
                      props))
       "\n}"))

(defn generate
  [theme-name cm]
  (let [family (str (cm :font/terminal-family) " " (cm :font/weight))
        size   (cm :font/size)]
    (str "/* Generated from " theme-name " — do not edit */\n\n"
         "* {\n"
         "    font-family: \"" family "\", monospace;\n"
         "    font-size: " size "pt;\n"
         "    border: none;\n"
         "    border-radius: 0;\n"
         "    padding: 0;\n"
         "    margin: 0;\n"
         "    min-height: 0;\n"
         "}\n\n"
         (str/join "\n\n" (map #(render-block cm %) blocks))
         "\n")))
