(ns color-maps.fish
  (:require [theme-core :as tc]))

(def color-map
  ;; Values are hex strings or special fish color literals.
  {:fish/fish-color-autosuggestion  :syntax/comment
   :fish/fish-color-cancel          "-r"
   :fish/fish-color-command         :syntax/keyword
   :fish/fish-color-comment         :syntax/comment
   :fish/fish-color-cwd             :syntax/constant
   :fish/fish-color-cwd-root        :ui/error
   :fish/fish-color-end             :ui/success
   :fish/fish-color-error           :ui/error
   :fish/fish-color-escape          :syntax/method
   :fish/fish-color-history-current "--bold"
   :fish/fish-color-host            :syntax/function
   :fish/fish-color-host-remote     :syntax/variable
   :fish/fish-color-normal          "normal"
   :fish/fish-color-operator        :syntax/operator
   :fish/fish-color-param           :syntax/variable
   :fish/fish-color-quote           :syntax/string
   :fish/fish-color-redirection     (tc/str-cat :syntax/method " --bold")
   :fish/fish-color-search-match    (tc/str-cat "--background=" :ui/highlight)
   :fish/fish-color-selection       (tc/str-cat "--bold --background=" :ui/selection-bg)
   :fish/fish-color-status          :ui/error
   :fish/fish-color-user            :syntax/constant
   :fish/fish-color-valid-path      "--underline"
   :fish/fish-pager-color-completion        "normal"
   :fish/fish-pager-color-description       (tc/str-cat :syntax/comment " -i")
   :fish/fish-pager-color-prefix            "normal --bold --underline"
   :fish/fish-pager-color-progress          (tc/str-cat :ui/fg " --background=" :ui/selection-bg)
   :fish/fish-pager-color-selected-background "-r"})
