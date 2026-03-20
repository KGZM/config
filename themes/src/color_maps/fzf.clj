(ns color-maps.fzf)

(def color-map
  {:fzf/fg          :ui/fg
   :fzf/bg          :ui/bg
   :fzf/hl          :ui/match
   :fzf/fg+         :ui/fg
   :fzf/bg+         :ui/highlight
   :fzf/hl+         :syntax/keyword
   :fzf/info        :syntax/comment
   :fzf/prompt      :syntax/keyword
   :fzf/pointer     :ui/cursor-bg
   :fzf/marker      :ui/success
   :fzf/spinner     :syntax/type
   :fzf/header      :syntax/comment
   :fzf/border      :ui/border-inactive
   :fzf/separator   :ui/border-inactive
   :fzf/gutter      :ui/bg-alt})
