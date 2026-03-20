(ns foot
  (:require [paur.fs      :as fs]
            [paur.package :as p]))

(p/manifest :foot
  :depends [:themes]

  (stage [ctx]
    (fs/stage-files ctx
      [[:put [:src "foot.ini"]          [:stage ".config/foot/foot.ini"]]
       [:put [:themes/build "foot-theme.ini"]  [:stage ".config/foot/theme.ini"]]])))
