(ns test-gamma
  (:require [paur.fs      :as fs]
            [paur.package :as p]))

(p/manifest :test-gamma
  :depends [:test-beta]
  (stage [ctx]
    (fs/put (fs/src ctx "files/gamma.txt") (fs/stage ctx ".config/test/gamma.txt"))))
