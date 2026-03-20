#!/usr/bin/env bb
;; kitty-panel-launcher.bb — launch a kitty panel with a daemon script

(require '[babashka.process :refer [exec]]
         '[clojure.string :as str])

(let [args *command-line-args*
      edge (or (some #(when (str/starts-with? % "--edge=") (subs % 7)) args) "bottom")
      daemon-args (remove #(str/starts-with? % "--edge=") args)
      [daemon-cmd & daemon-rest] daemon-args
      ;; Resolve absolute path for daemon-cmd if it exists locally
      abs-daemon (if (and daemon-cmd (.exists (java.io.File. daemon-cmd)))
                   (.getAbsolutePath (java.io.File. daemon-cmd))
                   daemon-cmd)]
  (if-not daemon-cmd
    (do (println "Usage: kitty-panel-launcher.bb [--edge=top|bottom] <daemon-cmd> [args...]")
        (System/exit 1))
    (exec (apply vector
                 "kitty" "+kitten" "panel"
                 "-o" "allow_remote_control=yes"
                 (str "--edge=" edge)
                 "--lines=1"
                 "--layer=overlay"
                 "--"
                 abs-daemon daemon-rest))))
