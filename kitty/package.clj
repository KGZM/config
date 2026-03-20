(ns kitty
  (:require [paur.fs      :as fs]
            [paur.package :as p]))

(p/manifest :kitty
  :depends [:themes]

  (stage [ctx]
    (fs/stage-files ctx
      [[:put [:src "kitty.conf"]                [:stage ".config/kitty/kitty.conf"]]
       [:put [:themes/build "kitty.conf"]       [:stage ".config/kitty/current-theme.conf"]]
       [:put [:themes/build "kitty-fonts.conf"] [:stage ".config/kitty/fonts.conf"]]])))
