(ns color-maps.qutebrowser)

(def color-map
  ;; Palette refs (yellow, violet) fall through to :palette via resolver.
  {:qutebrowser/bg          :ui/bg
   :qutebrowser/bg-alt      :ui/bg-alt
   :qutebrowser/fg          :ui/fg
   :qutebrowser/comment     :syntax/comment
   :qutebrowser/highlight   :ui/highlight
   :qutebrowser/border      :ui/border-inactive
   :qutebrowser/selection   :ui/selection-bg
   :qutebrowser/accent      :syntax/keyword
   :qutebrowser/link        :ui/link
   :qutebrowser/string      :syntax/string
   :qutebrowser/error       :ui/error
   :qutebrowser/warning     :ui/warning
   :qutebrowser/match       :ui/match
   :qutebrowser/success     :ui/success
   :qutebrowser/yellow      :yellow
   :qutebrowser/violet      :violet
   :qutebrowser/isearch-bg  :ui/isearch-bg
   :qutebrowser/isearch-fg  :ui/isearch-fg})
