(ns circular-b
  (:require [paur.fs      :as fs]
            [paur.package :as p]))

(p/manifest :circular-b
  :depends [:circular-a]
  (stage [ctx]
    (fs/put (fs/src ctx "files/circular-b.txt") (fs/stage ctx ".config/test/circular-b.txt"))))
