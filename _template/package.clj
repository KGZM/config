(ns my-package
  (:require [paur.fs      :as fs]
            [paur.package :as p]))

(p/manifest :my-package
  ;; :depends [:other-package]

  ;; (prereq [ctx]
  ;;   (when-not (fs/which "some-tool")
  ;;     (p/fail "some-tool required"))
  ;;   true)

  ;; (prepare [ctx]
  ;;   (fs/sh "some-tool" "-f" (str (fs/src ctx "input")) "-o" (str (fs/build ctx "output"))))

  (stage [ctx]
    (fs/put (fs/src ctx "myfile") (fs/stage ctx ".config/app/myfile"))))
