(ns emacs
  (:require [paur.fs      :as fs]
            [paur.package :as p]
            [babashka.fs  :as bfs]))

(p/manifest :emacs
  :depends [:themes]

  (stage [ctx]
    (let [build-dir   (bfs/parent (fs/resolve-spec ctx [:themes/build "theme.edn"]))
          theme-file  (first (filter bfs/regular-file?
                                     (bfs/glob (str build-dir) "theme-*-theme.el")))
          theme-name  (str (bfs/file-name theme-file))]
      (let [base [[:tree [:src "doom"]               [:stage ".config/doom"]]
                  [:put  [:themes/build theme-name]  [:stage (str ".config/doom/themes/" theme-name)]]
                  [:put  [:themes/build "current-theme.el"] [:stage ".config/doom/current-theme.el"]]]
            linux-ops (when (.contains (System/getProperty "os.name") "Linux")
                        [[:put [:src "systemd/emacs.service"] [:stage ".config/systemd/user/emacs.service"]]])]
        (fs/stage-files ctx (concat base linux-ops)))))

  (post-install [ctx]
    ;; Doom CLI lives in the emacs install, not in config — symlink it onto PATH
    (let [link   (fs/home ".local/bin/doom")
          target (fs/home ".config/emacs/bin/doom")]
      (bfs/create-dirs (bfs/parent link))
      (bfs/delete-if-exists link)
      (bfs/create-sym-link link target))
    ;; Ensure local module extension file exists (untracked, machine-specific)
    (let [local-init (fs/home ".config/doom/local/local-init.el")]
      (when-not (bfs/exists? local-init)
        (bfs/create-dirs (bfs/parent local-init))
        (spit (str local-init) ";; Local Doom module additions for this machine.\n;; (setq my/local-modules\n;;   '(;; :lang python\n;;     ))\n")))))
