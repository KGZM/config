(defn post-install [ctx]
  (when (fs/which "fish")
    (fs/sh "fish" (str (fs/home ".config/fish/fish-theme.fish")))))
