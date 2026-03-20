(ns scroll
  (:require [paur.fs          :as fs]
            [paur.package     :as p]
            [babashka.fs      :as bfs]
            [babashka.process :as proc]
            [clojure.string   :as str]))

(p/manifest :scroll
  :tags [:wm :wayland]
  :depends [:themes :launcha]

  (prereq [ctx]
    (println "Validating bindings...")
    (let [{:keys [out exit]}
          (proc/shell {:out :string :err :string :continue true}
                      "bb" "-cp" (str (fs/src ctx))
                      (str (fs/src ctx "scroll-gen-bindings.bb"))
                      (str (fs/src ctx "bindings.clj")))
          n (count (filter #(str/starts-with? (str/triml %) "bindsym") (str/split-lines out)))]
      (when-not (zero? exit)
        (p/fail "scroll-gen-bindings.bb failed — bindings may be invalid"))
      (when (< n 50)
        (p/fail (str "Only " n " bindsym lines generated (expected ≥50)")))
      (println (str "  OK — " n " bindsym lines")))
    true)

  (prepare [ctx]
    (fs/sh "bb" "-cp" (str (fs/src ctx))
           (str (fs/src ctx "scroll-gen-bindings.bb"))
           (str (fs/src ctx "bindings.clj"))
           "--conf" (str (fs/build ctx "bindings.conf"))
           "--edn"  (str (fs/build ctx "bindings.edn"))))

  (stage [ctx]
    (fs/put (fs/resolve-spec ctx [:themes/build "scroll-colors.conf"]) (fs/stage ctx ".config/scroll/colors.conf"))
    (fs/put (fs/src ctx "config")             (fs/stage ctx ".config/scroll/config"))
    (fs/put (fs/src ctx "bindings.clj")       (fs/stage ctx ".config/scroll/bindings.clj"))
    (fs/put (fs/build ctx "bindings.conf")    (fs/stage ctx ".config/scroll/bindings.conf"))
    (fs/put (fs/build ctx "bindings.edn")     (fs/stage ctx ".config/scroll/bindings.edn"))
    ;; Shared lib — deployed to classpath root for runtime bb scripts
    (fs/put (fs/src ctx "scroll_bindings.bb") (fs/stage ctx ".local/lib/scroll_bindings.bb"))
    ;; Scripts (755)
    (fs/put (fs/src ctx "scrollbar-status")           (fs/stage ctx ".local/bin/scrollbar-status")          {:mode "755"})
    (fs/put (fs/src ctx "scroll-gen-bindings.bb")    (fs/stage ctx ".local/bin/scroll-gen-bindings")        {:mode "755"})
    (fs/put (fs/src ctx "scroll-migrate-bindings.bb") (fs/stage ctx ".local/bin/scroll-migrate-bindings")   {:mode "755"})
    (fs/put (fs/src ctx "screenshot")                (fs/stage ctx ".local/bin/screenshot")                 {:mode "755"}))

  (post-install [ctx]
    (when-not (fs/which "scroll")
      (println "Note: scroll binary not found — configs deployed but scroll is not installed"))
    (when-not (fs/which "systemctl")
      (println "Note: systemd not available — scroll.service will not be startable"))
    (println)
    (println)
    (println "Next steps:")
    (println "  1. Reload systemd user units:")
    (println "     systemctl --user daemon-reload")
    (println)
    (println "  2. (Optional) Add service dependencies:")
    (println "     systemctl --user add-wants scroll.service mako.service")
    (println "     systemctl --user add-wants scroll.service swayidle.service")
    (println "     systemctl --user add-wants scroll.service scroll-which-key.service")
    (println "     systemctl --user add-wants scroll.service waybar.service")
    (println)
    (println "  3. Log out and select 'Scroll' from your login manager")
    (println)))
