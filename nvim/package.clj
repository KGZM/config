(ns nvim
  (:require [paur.fs      :as fs]
            [paur.package :as p]))

(p/manifest :nvim
  :depends [:themes]

  (stage [ctx]
    (fs/stage-files ctx
      [[:tree [:src "config"]                   [:stage ".config/nvim"]]
       [:put  [:themes/build "nvim-colors.lua"] [:stage ".config/nvim/colors/doom.lua"]]])))
