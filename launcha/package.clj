(ns launcha
  (:require [paur.fs      :as fs]
            [paur.package :as p]))

(p/manifest :launcha

  (stage [ctx]
    (fs/put (fs/src ctx "launcha")         (fs/stage ctx ".local/bin/launcha")         {:mode "755"})
    (fs/put (fs/src ctx "launcha-preview") (fs/stage ctx ".local/bin/launcha-preview") {:mode "755"})))
