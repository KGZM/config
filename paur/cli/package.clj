(ns paur-cli
  (:require [paur.fs      :as fs]
            [paur.package :as p]
            [babashka.fs  :as bfs]))

(p/manifest :paur-cli
  (post-install [ctx]
    (let [link   (fs/home ".local/bin/paur")
          target (bfs/path fs/config-root "paur/paur")]
      (bfs/create-dirs (bfs/parent link))
      (bfs/delete-if-exists link)
      (bfs/create-sym-link link target))))
