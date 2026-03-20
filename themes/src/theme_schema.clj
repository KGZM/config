(ns theme-schema)

;; Default semantic → palette mappings.
;; All values are keyword refs resolved against the flat theme map.

(def defaults
  {;; ── UI ──────────────────────────────────────────────────────────────────
   :ui/bg                      :bg
   :ui/fg                      :fg
   :ui/bg-alt                  :bg-alt
   :ui/fg-alt                  :fg-alt
   :ui/error                   :red
   :ui/warning                 :yellow
   :ui/success                 :green
   :ui/match                   :orange
   :ui/link                    :blue
   :ui/cursor-bg               :blue
   :ui/cursor-fg               :bg
   :ui/selection-bg            :dark-blue
   :ui/selection-fg            :fg
   :ui/region                  :dark-blue
   :ui/highlight               :base3
   :ui/border-focus            :dark-blue
   :ui/border-inactive         :base3
   :ui/isearch-fg              :bg
   :ui/isearch-bg              :blue
   :ui/search-dim-bg           :base4
   :ui/line-number-fg          :base4
   :ui/line-number-current-fg  :fg
   :ui/modeline-fg             :fg
   :ui/modeline-bg             :base3
   :ui/modeline-fg-alt         :grey
   :ui/modeline-bg-inactive    :bg-alt
   :ui/vc-added                :green
   :ui/vc-modified             :orange
   :ui/vc-deleted              :red

   ;; ── Syntax ────────────────────────────────────────────────────────────
   :syntax/keyword             :blue
   :syntax/builtin             :magenta
   :syntax/function            :blue
   :syntax/method              :cyan
   :syntax/type                :yellow
   :syntax/string              :green
   :syntax/number              :orange
   :syntax/constant            :violet
   :syntax/operator            :blue
   :syntax/variable            :fg
   :syntax/comment             :grey
   :syntax/doc-comment         :grey

   ;; ── Font ──────────────────────────────────────────────────────────────
   :font/size                  "16"
   :font/weight                "Light"
   :font/terminal-family       "Iosevka Term"
   :font/monospace-family      "Iosevka"

   ;; ── Characters ────────────────────────────────────────────────────────
   :char/sep-minor             "·"
   :char/sep-major             "·"

   ;; ── Terminal ──────────────────────────────────────────────────────────
   :terminal/black             :bg
   :terminal/red               :red
   :terminal/green             :green
   :terminal/yellow            :yellow
   :terminal/blue              :blue
   :terminal/magenta           :magenta
   :terminal/cyan              :cyan
   :terminal/white             :fg
   :terminal/bright-black      :grey
   :terminal/bright-red        :red
   :terminal/bright-green      :green
   :terminal/bright-yellow     :yellow
   :terminal/bright-blue       :blue
   :terminal/bright-magenta    :violet
   :terminal/bright-cyan       :teal
   :terminal/bright-white      :base8})
