(ns waybar
  (:require [paur.fs      :as fs]
            [paur.package :as p]))

(p/manifest :waybar
  :depends [:themes]

  (stage [ctx]
    (fs/stage-files ctx
      [[:put [:src "config.jsonc"]            [:stage ".config/waybar/config.jsonc"]]
       [:put [:src "waybar.service"]          [:stage ".config/systemd/user/waybar.service"]]
       [:put [:themes/build "waybar.css"]     [:stage ".config/waybar/style.css"]]]))

  (post-install [ctx]
    (when-not (fs/which "waybar")
      (println "Note: waybar not found in PATH — configs deployed but waybar is not installed"))
    (println "Run: systemctl --user daemon-reload")))
