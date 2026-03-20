(ns test-beta
  (:require [paur.fs      :as fs]
            [paur.package :as p]))

(p/manifest :test-beta
  :depends [:test-alpha]
  (stage [ctx]
    (fs/put (fs/src ctx "files/beta.txt") (fs/stage ctx ".config/test/beta.txt"))))
