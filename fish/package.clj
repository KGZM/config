(ns fish
  (:require [paur.fs      :as fs]
            [paur.package :as p]))

(p/manifest :fish
  :depends [:themes]

  (stage [ctx]
    (fs/stage-files ctx
      [[:put  [:src "config.fish"]                    [:stage ".config/fish/config.fish"]]
       [:tree [:src "conf.d"]                         [:stage ".config/fish/conf.d"]]
       [:tree [:src "functions"]                      [:stage ".config/fish/functions"]]
       [:put  [:themes/build "fish-theme.fish"]       [:stage ".config/fish/fish-theme.fish"]]
       [:put  [:themes/build "fzf-colors.fish"]       [:stage ".config/fish/conf.d/fzf-colors.fish"]]
       [:put  [:themes/build "ls-colors.fish"]        [:stage ".config/fish/conf.d/ls-colors.fish"]]]))

  (post-install [ctx]
    (fs/sh "fish" (str (fs/home ".config/fish/fish-theme.fish")))))
