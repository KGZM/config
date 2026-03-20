(ns wezterm
  (:require [paur.fs      :as fs]
            [paur.package :as p]))

(p/manifest :wezterm
  :depends [:themes]

  (stage [ctx]
    (fs/stage-files ctx
      [[:put [:src "wezterm.lua"]          [:stage ".config/wezterm/wezterm.lua"]]
       [:put [:themes/build "wezterm.lua"] [:stage ".config/wezterm/colors.lua"]]])))
