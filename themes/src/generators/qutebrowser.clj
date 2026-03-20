(ns generators.qutebrowser
  (:require [clojure.string :as str]))

;; Palette shorthands: [python-var cm-key]
(def ^:private shorthands
  [["_bg"      :qutebrowser/bg]
   ["_bg_alt"  :qutebrowser/bg-alt]
   ["_fg"      :qutebrowser/fg]
   ["_comment" :qutebrowser/comment]
   ["_hl"      :qutebrowser/highlight]
   ["_sel"     :qutebrowser/selection]
   ["_accent"  :qutebrowser/accent]
   ["_blue"    :qutebrowser/link]
   ["_green"   :qutebrowser/string]
   ["_red"     :qutebrowser/error]
   ["_orange"  :qutebrowser/warning]
   ["_match"   :qutebrowser/match]
   ["_yellow"  :qutebrowser/yellow]
   ["_violet"  :qutebrowser/violet]])

;; Sections of python property assignments.
;; Value is a cm-keyword (shorthand var name from above) or a special tagged value.
(def ^:private sections
  [{:header "Completion"
    :entries [["c.colors.completion.fg"                          "_fg"]
              ["c.colors.completion.odd.bg"                      "_bg"]
              ["c.colors.completion.even.bg"                     "_bg_alt"]
              ["c.colors.completion.category.fg"                 "_accent"]
              ["c.colors.completion.category.bg"                 "_bg"]
              ["c.colors.completion.category.border.top"         "_bg"]
              ["c.colors.completion.category.border.bottom"      "_hl"]
              ["c.colors.completion.item.selected.fg"            "_fg"]
              ["c.colors.completion.item.selected.bg"            "_sel"]
              ["c.colors.completion.item.selected.border.top"    "_sel"]
              ["c.colors.completion.item.selected.border.bottom" "_sel"]
              ["c.colors.completion.item.selected.match.fg"      "_match"]
              ["c.colors.completion.match.fg"                    "_accent"]
              ["c.colors.completion.scrollbar.fg"                "_comment"]
              ["c.colors.completion.scrollbar.bg"                "_bg_alt"]]}
   {:header "Downloads"
    :entries [["c.colors.downloads.bar.bg"    "_bg_alt"]
              ["c.colors.downloads.start.fg"  "_bg"]
              ["c.colors.downloads.start.bg"  "_blue"]
              ["c.colors.downloads.stop.fg"   "_bg"]
              ["c.colors.downloads.stop.bg"   "_green"]
              ["c.colors.downloads.error.fg"  "_red"]
              ["c.colors.downloads.error.bg"  "_bg_alt"]]}
   {:header "Hints"
    :entries [["c.colors.hints.fg"       "_bg"]
              ["c.colors.hints.bg"       "_yellow"]
              ["c.colors.hints.match.fg" "_red"]]}
   {:header "Key hints"
    :entries [["c.colors.keyhint.fg"        "_fg"]
              ["c.colors.keyhint.suffix.fg" "_accent"]
              ["c.colors.keyhint.bg"        "_bg_alt"]]}
   {:header "Messages"
    :entries [["c.colors.messages.error.fg"       "_fg"]
              ["c.colors.messages.error.bg"       "_red"]
              ["c.colors.messages.error.border"   "_red"]
              ["c.colors.messages.warning.fg"     "_bg"]
              ["c.colors.messages.warning.bg"     "_orange"]
              ["c.colors.messages.warning.border" "_orange"]
              ["c.colors.messages.info.fg"        "_fg"]
              ["c.colors.messages.info.bg"        "_bg_alt"]
              ["c.colors.messages.info.border"    "_hl"]]}
   {:header "Prompts"
    :entries [["c.colors.prompts.fg"          "_fg"]
              ["c.colors.prompts.bg"          "_bg_alt"]
              ["c.colors.prompts.border"      "f'1px solid {_hl}'"]
              ["c.colors.prompts.selected.fg" "_fg"]
              ["c.colors.prompts.selected.bg" "_sel"]]}
   {:header "Status bar"
    :entries [["c.colors.statusbar.normal.fg"            "_fg"]
              ["c.colors.statusbar.normal.bg"            "_bg"]
              ["c.colors.statusbar.insert.fg"            "_bg"]
              ["c.colors.statusbar.insert.bg"            "_green"]
              ["c.colors.statusbar.passthrough.fg"       "_bg"]
              ["c.colors.statusbar.passthrough.bg"       "_accent"]
              ["c.colors.statusbar.private.fg"           "_fg"]
              ["c.colors.statusbar.private.bg"           "_bg_alt"]
              ["c.colors.statusbar.command.fg"           "_fg"]
              ["c.colors.statusbar.command.bg"           "_bg_alt"]
              ["c.colors.statusbar.command.private.fg"   "_fg"]
              ["c.colors.statusbar.command.private.bg"   "_bg_alt"]
              ["c.colors.statusbar.caret.fg"             "_fg"]
              ["c.colors.statusbar.caret.bg"             "_sel"]
              ["c.colors.statusbar.caret.selection.fg"   "_fg"]
              ["c.colors.statusbar.caret.selection.bg"   "_sel"]
              ["c.colors.statusbar.progress.bg"          "_accent"]
              ["c.colors.statusbar.url.fg"               "_fg"]
              ["c.colors.statusbar.url.error.fg"         "_red"]
              ["c.colors.statusbar.url.hover.fg"         "_comment"]
              ["c.colors.statusbar.url.success.http.fg"  "_orange"]
              ["c.colors.statusbar.url.success.https.fg" "_green"]
              ["c.colors.statusbar.url.warn.fg"          "_orange"]]}
   {:header "Tabs"
    :entries [["c.colors.tabs.bar.bg"                   "_bg"]
              ["c.colors.tabs.odd.fg"                   "_comment"]
              ["c.colors.tabs.odd.bg"                   "_bg"]
              ["c.colors.tabs.even.fg"                  "_comment"]
              ["c.colors.tabs.even.bg"                  "_bg"]
              ["c.colors.tabs.selected.odd.fg"          "_fg"]
              ["c.colors.tabs.selected.odd.bg"          "_bg_alt"]
              ["c.colors.tabs.selected.even.fg"         "_fg"]
              ["c.colors.tabs.selected.even.bg"         "_bg_alt"]
              ["c.colors.tabs.pinned.odd.fg"            "_green"]
              ["c.colors.tabs.pinned.odd.bg"            "_bg"]
              ["c.colors.tabs.pinned.even.fg"           "_green"]
              ["c.colors.tabs.pinned.even.bg"           "_bg"]
              ["c.colors.tabs.pinned.selected.odd.fg"   "_fg"]
              ["c.colors.tabs.pinned.selected.odd.bg"   "_sel"]
              ["c.colors.tabs.pinned.selected.even.fg"  "_fg"]
              ["c.colors.tabs.pinned.selected.even.bg"  "_sel"]
              ["c.colors.tabs.indicator.start"          "_accent"]
              ["c.colors.tabs.indicator.stop"           "_green"]
              ["c.colors.tabs.indicator.error"          "_red"]]}
   {:header "Webpage"
    :entries [["c.colors.webpage.bg"                     "_bg"]
              ["c.colors.webpage.preferred_color_scheme"  "'dark'"]]}])

(def ^:private font-props
  ["c.fonts.web.family.standard"
   "c.fonts.web.family.fixed"
   "c.fonts.web.family.sans_serif"
   "c.fonts.web.family.serif"])

(defn- render-shorthand [[var role] cm]
  (format "%-10s = '%s'" var (cm role)))

(defn- render-section [{:keys [header entries]}]
  (str "\n# ── " header (str/join "" (repeat (- 76 (count header)) "─")) "\n"
       (str/join "\n"
                 (map (fn [[prop val]]
                        (format "%-47s = %s" prop val))
                      entries))))

(defn generate [theme-name cm]
  (let [font-family (cm :font/terminal-family)
        font-size   (cm :font/size)]
    (str "# Generated from " theme-name " — do not edit\n"
         "# Sourced by ~/.config/qutebrowser/config.py\n\n"
         "# ── Palette shorthands ────────────────────────────────────────────────────────\n"
         (str/join "\n" (map #(render-shorthand % cm) shorthands))
         "\n"
         (str/join "" (map render-section sections))
         "\n\n"
         "# ── Web fonts ────────────────────────────────────────────────────────────────\n"
         (str/join "\n"
                   (map #(format "%-36s = '%s'" % font-family) font-props))
         "\n"
         (format "%-36s = '%s'" "c.fonts.default_size" (str font-size "pt"))
         "\n")))
