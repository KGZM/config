(ns orphan-test
  (:require [paur.fs      :as fs]
            [paur.package :as p]))

(p/manifest :orphan-test
  (stage [ctx]
    ;; files/ mirrors $HOME layout directly — put-dir preserves relative paths
    (fs/put-dir (fs/src ctx "files") (fs/stage ctx))))
