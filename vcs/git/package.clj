(ns git
  (:require [paur.fs      :as fs]
            [paur.package :as p]))

(p/manifest :git
  (prepare [ctx]
    (spit (str (fs/build ctx "gitconfig"))
          (str "[user]\n"
               "    name = "  (or (System/getenv "PAUR_USER_NAME")  "Your Name") "\n"
               "    email = " (or (System/getenv "PAUR_USER_EMAIL") "you@example.com") "\n")))

  (stage [ctx]
    (fs/put (fs/build ctx "gitconfig") (fs/stage ctx ".config/git/config"))))
