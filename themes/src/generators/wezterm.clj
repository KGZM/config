(ns generators.wezterm
  (:require [clojure.string :as str]))

;; Field order for the emitted Lua table.
;; Vectors emit as Lua arrays; everything else as a quoted string.
(def ^:private field-order
  [:wezterm/foreground :wezterm/background :wezterm/cursor-bg :wezterm/cursor-fg :wezterm/selection-bg :wezterm/selection-fg
   :wezterm/ansi :wezterm/brights
   :wezterm/tab-bar-bg :wezterm/tab-active-bg :wezterm/tab-active-fg
   :wezterm/tab-inactive-bg :wezterm/tab-inactive-fg
   :wezterm/tab-hover-bg :wezterm/tab-hover-fg
   :wezterm/bar-bg :wezterm/status-accent :wezterm/status-fg :wezterm/dim-fg :wezterm/string-fg])

(defn- lua-key [k]
  (str/replace (name k) "-" "_"))

(defn- lua-val [v]
  (if (vector? v)
    (str "{ " (str/join ", " (map #(str "\"" % "\"") v)) " }")
    (str "\"" v "\"")))

(defn generate
  "Returns a flat Lua table string. wezterm.lua assembles config.colors from it."
  [theme-name cm]
  (str "-- Generated from " theme-name " — do not edit\n"
       "return {\n"
       (str/join ""
                 (map (fn [k]
                        (format "  %-20s = %s,\n" (lua-key k) (lua-val (cm k))))
                      field-order))
       (let [size   (cm :font/size)
             family (str (cm :font/terminal-family) " " (cm :font/weight))]
         (str (format "  %-20s = %s,\n" "sep_minor" (str "\"" (cm :char/sep-minor) "\""))
              (format "  %-20s = %s,\n" "sep_major" (str "\"" (cm :char/sep-major) "\""))
              (format "  %-20s = %s,\n" "font_size" size)
              (format "  %-20s = { %s },\n" "fonts" (str "\"" family "\""))))
       "}\n"))
