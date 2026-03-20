(ns mise
  (:require [paur.fs      :as fs]
            [paur.package :as p]))

(p/manifest :mise
  (stage [ctx]
    (fs/put-dir (fs/src ctx "conf.d") (fs/stage ctx ".config/mise/conf.d"))
    (fs/put (fs/src ctx "mise.fish") (fs/stage ctx ".config/fish/conf.d/mise.fish")))

  (post-install [ctx]
    ;; Ensure user config exists for `mise use -g` to write into
    (fs/sh "touch" "-a" (str (fs/home ".config/mise/config.toml")))))
