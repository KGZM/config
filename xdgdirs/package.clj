(ns xdgdirs
  (:require [paur.fs      :as fs]
            [paur.package :as p]
            [babashka.fs  :as bfs]))

(p/manifest :xdgdirs
  (stage [ctx]
    (fs/put (fs/src ctx "user-dirs.dirs") (fs/stage ctx ".config/user-dirs.dirs")))

  (post-install [ctx]
    (doseq [dir ["desktop" "downloads" "templates" "public"
                 "documents" "music" "pictures" "videos"]]
      (bfs/create-dirs (fs/home "junk/xdg" dir)))))
