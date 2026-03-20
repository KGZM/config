(ns circular-a
  (:require [paur.fs      :as fs]
            [paur.package :as p]))

(p/manifest :circular-a
  :depends [:circular-b]
  (stage [ctx]
    (fs/put (fs/src ctx "files/circular-a.txt") (fs/stage ctx ".config/test/circular-a.txt"))))
