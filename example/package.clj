;;; Example package — reference for paur conventions.
;;;
;;; paur up [pkg...]   build + deploy (no args = redeploy all deployed)
;;; paur down <pkg>    uninstall
;;; paur diff <pkg>    diff deployed vs $HOME
;;; paur verify <pkg>  check deployed files match $HOME
;;;
;;; ctx keys available in all hooks:
;;;   :src    — package source directory (config-root/example/)
;;;   :build  — tmpfs scratch directory, cleaned automatically
;;;   :stage  — staging root (maps to $HOME on deploy)
;;;   :staged — map of dep keyword → dep's staged files/ dir

(ns example
  (:require [paur.fs      :as fs]
            [paur.package :as p]))

(p/manifest :example
  ;; ── Metadata ────────────────────────────────────────────────────────────────
  :depends [:themes]   ; built and deployed before this package

  ;; ── prereq ──────────────────────────────────────────────────────────────────
  ;; Optional. Check tools/env before any builds start.
  ;; Return falsy or call p/fail to abort the entire run.
  (prereq [ctx]
    true)

  ;; ── prepare ─────────────────────────────────────────────────────────────────
  ;; Optional. Runs before stage. Output goes into ctx :build (tmpfs).
  ;; Access a dependency's staged files via fs/staged-path.
  ;;
  ;; To consume theme colors, read the staged theme.edn from the :themes dep:
  ;;   (clojure.edn/read-string (slurp (str (fs/staged-path ctx :themes ".config/theme.edn"))))
  ;; Returns a map of UI role keywords → hex color strings.
  (prepare [ctx]
    (spit (str (fs/build ctx "app.conf")) "# generated config\n"))

  ;; ── stage ───────────────────────────────────────────────────────────────────
  ;; Required. Populate ctx :stage — paths map to $HOME on deploy.
  ;; fs/put skips writes when source and dest are identical.
  (stage [ctx]
    (fs/put (fs/src ctx "config.yaml")    (fs/stage ctx ".config/app/config.yaml"))
    (fs/put (fs/build ctx "app.conf")     (fs/stage ctx ".config/app/app.conf"))
    ;; For executables, pass :mode
    ;; (fs/put (fs/src ctx "app-helper") (fs/stage ctx ".local/bin/app-helper") {:mode "755"})
    ;; For a whole directory tree:
    ;; (fs/put-dir (fs/src ctx "icons") (fs/stage ctx ".local/share/icons/app"))
    )

  ;; ── post-install ────────────────────────────────────────────────────────────
  ;; Optional. Runs after files are deployed to $HOME.
  ;; Do NOT auto-start services here — paur doesn't own the service lifecycle.
  (post-install [ctx]
    (println "example deployed"))

  ;; Other hooks (all optional):
  ;;
  ;; (pre-install [ctx] ...)    ; runs before deployment; abort on error
  ;; (pre-uninstall [ctx] ...)  ; runs before uninstall; abort on error
  ;; (post-uninstall [ctx] ...) ; runs after uninstall
  )
