(ns prereq-fail
  (:require [paur.fs      :as fs]
            [paur.package :as p]))

(p/manifest :prereq-fail
  (prereq [ctx]
    (println "    Intentionally failing prerequisite check...")
    false)
  (stage [ctx]
    (fs/put (fs/src ctx "test.txt") (fs/stage ctx ".config/test/prereq-fail.txt"))))
