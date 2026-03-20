(ns color-maps.wezterm)

(def color-map
  {:wezterm/foreground      :ui/fg
   :wezterm/background      :ui/bg
   :wezterm/cursor-bg       :ui/cursor-bg
   :wezterm/cursor-fg       :ui/cursor-fg
   :wezterm/selection-bg    :ui/selection-bg
   :wezterm/selection-fg    :ui/selection-fg
   :wezterm/ansi            [:terminal/black  :terminal/red     :terminal/green  :terminal/yellow
                             :terminal/blue   :terminal/magenta :terminal/cyan   :terminal/white]
   :wezterm/brights         [:terminal/bright-black   :terminal/bright-red     :terminal/bright-green  :terminal/bright-yellow
                             :terminal/bright-blue    :terminal/bright-magenta :terminal/bright-cyan   :terminal/bright-white]
   :wezterm/tab-bar-bg      :ui/bg-alt
   :wezterm/tab-active-bg   :ui/bg-alt
   :wezterm/tab-active-fg   :ui/fg
   :wezterm/tab-inactive-bg :ui/bg-alt
   :wezterm/tab-inactive-fg :syntax/comment
   :wezterm/tab-hover-bg    :ui/highlight
   :wezterm/tab-hover-fg    :ui/fg
   :wezterm/bar-bg          :ui/bg-alt
   :wezterm/status-accent   :syntax/keyword
   :wezterm/status-fg       :ui/fg
   :wezterm/dim-fg          :syntax/comment
   :wezterm/string-fg       :syntax/string})
