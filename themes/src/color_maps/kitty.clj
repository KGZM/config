(ns color-maps.kitty)

(def color-map
  {:kitty/background      :ui/bg
   :kitty/foreground      :ui/fg
   :kitty/cursor          :ui/cursor-bg
   :kitty/cursor-text     :ui/cursor-fg
   :kitty/selection-bg    :ui/selection-bg
   :kitty/selection-fg    :ui/selection-fg
   :kitty/url             :ui/link
   :kitty/active-border   :ui/border-focus
   :kitty/inactive-border :ui/border-inactive
   :kitty/bell-border     :ui/error
   :kitty/tab-bar-bg      :ui/bg
   :kitty/active-tab-bg   :ui/selection-bg
   :kitty/active-tab-fg   :ui/fg
   :kitty/inactive-tab-bg :ui/bg-alt
   :kitty/inactive-tab-fg :syntax/comment
   :kitty/mark1-bg        :ui/isearch-bg
   :kitty/mark1-fg        :ui/isearch-fg
   :kitty/mark2-bg        :ui/search-dim-bg
   :kitty/mark2-fg        :ui/fg

   :kitty/black           :terminal/black    :kitty/bright-black   :terminal/bright-black
   :kitty/red             :terminal/red      :kitty/bright-red     :terminal/bright-red
   :kitty/green           :terminal/green    :kitty/bright-green   :terminal/bright-green
   :kitty/yellow          :terminal/yellow   :kitty/bright-yellow  :terminal/bright-yellow
   :kitty/blue            :terminal/blue     :kitty/bright-blue    :terminal/bright-blue
   :kitty/magenta         :terminal/magenta  :kitty/bright-magenta :terminal/bright-magenta
   :kitty/cyan            :terminal/cyan     :kitty/bright-cyan    :terminal/bright-cyan
   :kitty/white           :terminal/white    :kitty/bright-white   :terminal/bright-white})
