;; Ensure user config exists for `mise use -g` to write into.
(defn post-install [_ctx]
  (fs/sh "touch" "-a" (str (fs/home ".config/mise/config.toml"))))
