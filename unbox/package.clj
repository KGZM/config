(ns unbox
  (:require [paur.fs      :as fs]
            [paur.package :as p]))

(p/manifest :unbox
  (stage [ctx]
    (doseq [script ["unbox" "unbox-export-bin" "unbox-export-app"]]
      (fs/put (fs/src ctx (str "bin/" script))
              (fs/stage ctx (str ".local/bin/" script))
              {:mode "755"}))
    (doseq [tmpl ["quadlet.container" "quadlet.image"]]
      (fs/put (fs/src ctx (str "templates/" tmpl))
              (fs/stage ctx (str ".local/share/unbox/templates/" tmpl)))))

  (post-install [ctx]
    (fs/sh "mkdir" "-p" (str (fs/home "containers")))))
