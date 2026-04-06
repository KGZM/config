(defn post-install [_ctx]
  (when-not (fs/which "waybar")
    (println "Note: waybar not found in PATH — configs deployed but waybar is not installed"))
  (println "Run: systemctl --user daemon-reload"))
