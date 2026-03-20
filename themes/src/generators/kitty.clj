(ns generators.kitty
  (:require [clojure.string :as str]))

;; [output-key cm-key] — nil entries become blank lines, strings become comments
(def ^:private entries
  [["background"            :kitty/background]
   ["foreground"            :kitty/foreground]
   ["cursor"                :kitty/cursor]
   ["cursor_text_color"     :kitty/cursor-text]
   ["selection_background"  :kitty/selection-bg]
   ["selection_foreground"  :kitty/selection-fg]
   ["url_color"             :kitty/url]
   nil
   "# Window borders"
   ["active_border_color"   :kitty/active-border]
   ["inactive_border_color" :kitty/inactive-border]
   ["bell_border_color"     :kitty/bell-border]
   nil
   "# Tab bar"
   ["tab_bar_background"      :kitty/tab-bar-bg]
   ["active_tab_background"   :kitty/active-tab-bg]
   ["active_tab_foreground"   :kitty/active-tab-fg]
   ["inactive_tab_background" :kitty/inactive-tab-bg]
   ["inactive_tab_foreground" :kitty/inactive-tab-fg]
   nil
   "# Search marks"
   ["mark1_background"  :kitty/mark1-bg]
   ["mark1_foreground"  :kitty/mark1-fg]
   ["mark2_background"  :kitty/mark2-bg]
   ["mark2_foreground"  :kitty/mark2-fg]])

;; [comment-label normal-key bright-key] — color numbers are implicit from position
(def ^:private ansi-colors
  [["black"   :kitty/black   :kitty/bright-black]
   ["red"     :kitty/red     :kitty/bright-red]
   ["green"   :kitty/green   :kitty/bright-green]
   ["yellow"  :kitty/yellow  :kitty/bright-yellow]
   ["blue"    :kitty/blue    :kitty/bright-blue]
   ["magenta" :kitty/magenta :kitty/bright-magenta]
   ["cyan"    :kitty/cyan    :kitty/bright-cyan]
   ["white"   :kitty/white   :kitty/bright-white]])

(defn- render-entry [cm e]
  (cond
    (nil? e)    ""
    (string? e) e
    :else       (format "%-30s%s" (first e) (cm (second e)))))

(defn- ps-name [family weight suffix]
  (str/join "-" (filter some? [(str/replace family " " "-") weight suffix])))

(defn generate-fonts [theme-name cm]
  (let [family (cm :font/terminal-family)
        weight (cm :font/weight)
        size   (cm :font/size)]
    (str "# Generated from " theme-name " — do not edit\n\n"
         (format "%-20s family='%s' postscript_name=%s\n" "font_family"      family (ps-name family weight nil))
         (format "%-20s family='%s' postscript_name=%s\n" "bold_font"        family (ps-name family nil   nil))
         (format "%-20s family='%s' postscript_name=%s\n" "italic_font"      family (ps-name family weight "Italic"))
         (format "%-20s family='%s' postscript_name=%s\n" "bold_italic_font" family (ps-name family nil   "Italic"))
         "font_size " size ".0\n")))

(defn generate [theme-name cm]
  (str "# Generated from " theme-name " — do not edit\n\n"
       (str/join "\n" (map #(render-entry cm %) entries))
       "\n"
       (str/join "\n"
                 (map-indexed (fn [i [label normal bright]]
                                (str "# " label "\n"
                                     (format "%-30s%s" (str "color" i)      (cm normal)) "\n"
                                     (format "%-30s%s" (str "color" (+ i 8)) (cm bright))))
                              ansi-colors))
       "\n"))
