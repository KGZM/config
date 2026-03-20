(ns test-alpha
  (:require [paur.fs      :as fs]
            [paur.package :as p]))

(p/manifest :test-alpha
  (stage [ctx]
    (fs/put (fs/src ctx "files/hello.txt") (fs/stage ctx ".config/test/hello.txt"))
    (fs/put (fs/src ctx "files/world.txt") (fs/stage ctx ".config/test/world.txt"))))
