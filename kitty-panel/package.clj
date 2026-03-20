(p/manifest :kitty-panel
  (prepare [ctx]
    (let [theme-edn (str (System/getenv "HOME") "/.config/theme.edn")]
      (when-not (fs/exists? theme-edn)
        (p/fail "theme.edn not found. Please deploy themes first."))))
  
  (stage [ctx]
    (p/copy-files ctx ["kitty-panel-launcher.bb" "kitty-panel-daemon-clock.bb" "kitty-panel-daemon-main.bb"])))
