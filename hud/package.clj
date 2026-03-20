(ns hud
  (:require [paur.fs      :as fs]
            [paur.package :as p]))

(p/manifest :hud
  :tags [:wm :wayland]
  :depends [:scroll :themes]

  (stage [ctx]
    (fs/stage-files ctx
      [;; Shared lib
       [:put [:src "lib/kitty_panel.bb"]              [:stage ".local/lib/kitty_panel.bb"]]
       ;; which-key
       [:put [:src "which-key/launch"]                [:stage ".local/bin/hud-wk-launch"]      {:mode "755"}]
       [:put [:src "which-key/which-key.bb"]          [:stage ".local/bin/hud-wk"]             {:mode "755"}]
       ;; palette
       [:put [:src "palette/launch"]                  [:stage ".local/bin/hud-palette-launch"] {:mode "755"}]
       [:put [:src "palette/palette.bb"]              [:stage ".local/bin/hud-palette"]        {:mode "755"}]
       ;; Systemd
       [:put [:src "systemd/which-key.service"]       [:stage ".config/systemd/user/hud-which-key.service"]]])))
