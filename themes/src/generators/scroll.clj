(ns generators.scroll
  (:require [clojure.string :as str]))

(defn generate
  "Returns a scroll colors.conf string from the scroll color-map output."
  [theme-name {:scroll/keys [border-focus border-inactive bg fg cursor-bg
                      comment selection-bg error wallpaper]}]
  (str/join "\n"
            [(str "# Generated from " theme-name " — do not edit")
             ""
             "# ── Window borders ────────────────────────────────────────────────────────────"
             "# client.focused <border> <background> <text> <indicator> <child_border>"
             (str "client.focused          " border-focus    "    " bg " " fg " " cursor-bg " " border-focus)
             (str "client.focused_inactive " border-inactive " "   bg " " fg " " cursor-bg " " border-inactive)
             (str "client.unfocused        " border-inactive " "   bg " " fg " " cursor-bg " " border-inactive)
             (str "client.urgent           " error           "           " bg " " fg " " error     " " error)
             ""
             "# ── Bar colors ────────────────────────────────────────────────────────────────"
             (str "set $bar_bg         " bg)
             (str "set $bar_fg         " fg)
             (str "set $bar_dim        " comment)
             (str "set $bar_accent     " selection-bg)
             (str "set $bar_urgent     " error)
             ""
             "# ── Wallpaper ─────────────────────────────────────────────────────────────────"
             (str "output * bg " wallpaper " solid_color")
             ""]))
