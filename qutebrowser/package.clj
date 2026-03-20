(ns qutebrowser
  (:require [paur.fs      :as fs]
            [paur.package :as p]))

(p/manifest :qutebrowser
  :depends [:themes]

  (stage [ctx]
    (fs/stage-files ctx
      [[:put [:src "config.py"]                        [:stage ".config/qutebrowser/config.py"]]
       [:put [:themes/build "qutebrowser-colors.py"]   [:stage ".config/qutebrowser/colors.py"]]
       [:put [:themes/build "qutebrowser-user.css"]    [:stage ".config/qutebrowser/user.css"]]])))
