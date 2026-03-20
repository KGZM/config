(ns paur.deploy
  (:require [babashka.fs      :as bfs]
            [babashka.process :as proc]
            [clojure.java.io  :as io]
            [clojure.set      :as cset]
            [clojure.string   :as str]
            [paur.fs          :as fs]
            [paur.deps        :as deps]
            [paur.package     :as package]))

;; ── Output helpers ────────────────────────────────────────────────────────────

(defn- log! [& parts]
  (when fs/*log*
    (.write fs/*log* (str (str/join "" parts) "\n"))
    (.flush fs/*log*)))

;; Append a token to the current status line without a newline.
(defn- status! [& parts]
  (print (str/join "" parts))
  (flush))

;; ── Helpers ───────────────────────────────────────────────────────────────────

(defn- file-set [root]
  (if (bfs/exists? root)
    (->> (filter bfs/regular-file? (bfs/glob root "**" {:hidden true}))
         (map #(str (bfs/relativize root %)))
         (remove str/blank?)
         set)
    #{}))

(defn- sync-files
  "Install -C each file from src-root to dst-root. Returns {:files set :changed n}."
  [src-root dst-root]
  (let [files (file-set src-root)]
    (bfs/create-dirs dst-root)
    (let [changed (count (filter true? (map #(fs/put (bfs/path src-root %)
                                                     (bfs/path dst-root %))
                                           files)))]
      (log! "sync " (str src-root) " → " (str dst-root)
            "  " changed "/" (count files) " changed")
      {:files files :changed changed})))

(defn- warn-foreign-files [foreign force? fail?]
  (when (seq foreign)
    (status! (str "  (!" (count foreign) " foreign)"))
    (cond
      fail?   (throw (ex-info (str (count foreign) " foreign file(s) would be overwritten")
                              {:foreign (vec (sort foreign))}))
      force?  nil
      :else   (do
                (println)
                (println "  Files not tracked by any package will be overwritten:")
                (doseq [rel (sort foreign)] (println (str "    " rel)))
                (print "  Proceed? [Y/n] ") (flush)
                (let [answer (str/lower-case (str/trim (read-line)))]
                  (when (= "n" answer)
                    (throw (ex-info "Aborted: foreign files would be overwritten"
                                    {:foreign (vec (sort foreign))}))))))))

(defn- remove-store-orphans [store-root old-files new-files]
  (doseq [rel (cset/difference old-files new-files)]
    (let [f (bfs/path store-root rel)]
      (when (bfs/exists? f)
        (bfs/delete f)
        (log! "purged from store: " rel)))))

;; ── Build root ────────────────────────────────────────────────────────────────

;; One shared tmpfs dir per paur invocation; each package gets a subdir.
;; No cleanup needed — /tmp is tmpfs and evaporates on reboot.
(def build-root (bfs/path "/tmp/paur/build" (str (System/currentTimeMillis))))

;; ── Context ───────────────────────────────────────────────────────────────────

(defn- make-context [pkg-name stage-tmp]
  (let [dep-names (deps/get-depends pkg-name)
        pkg-build (bfs/path build-root (fs/cache-name pkg-name))]
    (bfs/create-dirs pkg-build)
    {:src        (str (deps/pkg-dir pkg-name))
     :build      (str pkg-build)
     :build-root (str build-root)
     :stage      (str stage-tmp)
     :staged     (into {}
                   (map (fn [d] [d (str (fs/staged-files-dir d))]) dep-names))}))

;; ── Build ─────────────────────────────────────────────────────────────────────

(defn build [pkg-name]
  (let [staged-files (fs/staged-files-dir pkg-name)
        stage-tmp    (bfs/path (bfs/create-temp-dir) "files")
        pkg          (package/load-package (deps/pkg-dir pkg-name) pkg-name)
        ctx          (make-context pkg-name stage-tmp)]

    (bfs/create-dirs stage-tmp)
    (bfs/create-dirs staged-files)

    (when (get-in pkg [:hooks :prereq])
      (status! "  prereq")
      (let [out (with-out-str (package/run-hook! pkg ctx :prereq))]
        (log! "prereq: " (str/trim out)))
      (status! " ok"))

    (when (get-in pkg [:hooks :prepare])
      (status! "  prepare")
      (let [out (with-out-str (package/run-hook pkg ctx :prepare))]
        (log! "prepare:\n" out)))

    (status! "  stage")
    (let [out (with-out-str (package/run-hook pkg ctx :stage))]
      (log! "stage:\n" out))

    (let [old-staged (file-set staged-files)
          {:keys [files changed]} (sync-files stage-tmp staged-files)]
      (when (pos? changed)
        (status! (str " (+" changed ")")))
      (remove-store-orphans staged-files old-staged files))))

;; ── Install ───────────────────────────────────────────────────────────────────

(defn- remove-home-orphans [deployed-root orphans force? fail?]
  (when (seq orphans)
    (doseq [rel orphans]
      (bfs/delete (bfs/path deployed-root rel))
      (log! "purged from store: " rel))
    (status! (str "  (-" (count orphans) " orphaned)"))
    (cond
      fail?
      (throw (ex-info (str (count orphans) " orphaned file(s) require cleanup")
                      {:orphans (vec (sort orphans))}))

      force?
      (doseq [rel orphans]
        (let [target (bfs/path fs/home-dir rel)]
          (when (bfs/exists? target)
            (bfs/delete target)
            (log! "removed orphan: " rel))))

      :else
      (do
        (println)
        (println "  Orphaned files (no longer in package):")
        (doseq [rel (sort orphans)] (println (str "    " rel)))
        (print "  Remove them? [y/N] ") (flush)
        (when (= "y" (str/lower-case (str/trim (read-line))))
          (doseq [rel orphans]
            (let [target (bfs/path fs/home-dir rel)]
              (when (bfs/exists? target)
                (bfs/delete target)
                (println (str "  removed: " rel))))))))))

(defn install
  "Deploy staged files to $HOME. Returns post-install output string (may be empty)."
  [pkg-name force? fail?]
  (let [staged-files   (fs/staged-files-dir pkg-name)
        deployed       (fs/deployed-dir pkg-name)
        deployed-root  (bfs/path deployed "files")
        old-files      (file-set deployed-root)
        pkg            (package/load-package (deps/pkg-dir pkg-name) pkg-name)
        ctx            {:src    (str (deps/pkg-dir pkg-name))
                        :stage  (str staged-files)
                        :staged {}}]

    (let [out (with-out-str (package/run-hook pkg ctx :pre-install))]
      (log! "pre-install:\n" out))

    (status! "  install")

    (let [incoming (file-set staged-files)
          foreign  (set (filter (fn [rel]
                                  (and (not (contains? old-files rel))
                                       (bfs/exists? (bfs/path fs/home-dir rel))))
                                incoming))]
      (warn-foreign-files foreign force? fail?)
      (let [{:keys [files]} (sync-files staged-files deployed-root)]
        (sync-files deployed-root fs/home-dir)
        (remove-home-orphans deployed-root (cset/difference old-files files) force? fail?)))

    (let [notes (with-out-str (package/run-hook pkg ctx :post-install))]
      (log! "post-install:\n" notes)
      (str/trim notes))))

;; ── Uninstall ─────────────────────────────────────────────────────────────────

(defn uninstall [pkg-name]
  (println (str "Uninstalling " (name pkg-name) "..."))
  (let [deployed (fs/deployed-dir pkg-name)]
    (when-not (bfs/exists? deployed)
      (throw (ex-info (str "Package not deployed: " (name pkg-name))
                      {:package pkg-name})))
    (let [pkg           (package/load-package (deps/pkg-dir pkg-name) pkg-name)
          ctx           {:src (str (deps/pkg-dir pkg-name)) :staged {}}
          deployed-root (bfs/path deployed "files")]
      (package/run-hook pkg ctx :pre-uninstall)
      (doseq [f (filter bfs/regular-file? (bfs/glob deployed-root "**" {:hidden true}))]
        (let [rel    (bfs/relativize deployed-root f)
              target (bfs/path fs/home-dir rel)]
          (when (bfs/exists? target)
            (bfs/delete target)
            (println (str "  removed: " rel)))))
      (package/run-hook pkg ctx :post-uninstall)
      (bfs/delete-tree deployed)
      (println (str "Uninstalled: " (name pkg-name))))))

;; ── Diff ──────────────────────────────────────────────────────────────────────

(defn diff [pkg-name]
  (let [deployed-root (bfs/path (fs/deployed-dir pkg-name) "files")]
    (when-not (bfs/exists? deployed-root)
      (println (str (name pkg-name) ": not deployed")) (System/exit 1))
    (doseq [f (filter bfs/regular-file? (bfs/glob deployed-root "**" {:hidden true}))]
      (let [rel    (bfs/relativize deployed-root f)
            target (bfs/path fs/home-dir rel)]
        (if-not (bfs/exists? target)
          (println (str "missing: " rel))
          (when-not (fs/same-content? f target)
            (let [{:keys [exit out]}
                  (proc/shell {:out :string :err :string :continue true}
                               "diff" "--color=always" "-u" (str f) (str target))]
              (when-not (zero? exit) (print out)))))))))

;; ── Verify ────────────────────────────────────────────────────────────────────

(defn verify [pkg-name]
  (let [deployed-root (bfs/path (fs/deployed-dir pkg-name) "files")]
    (when-not (bfs/exists? deployed-root)
      (println (str (name pkg-name) ": not deployed")) (System/exit 1))
    (let [mismatches
          (for [f    (filter bfs/regular-file? (bfs/glob deployed-root "**" {:hidden true}))
                :let [rel    (bfs/relativize deployed-root f)
                      target (bfs/path fs/home-dir rel)]
                :when (or (not (bfs/exists? target))
                          (not (fs/same-content? f target)))]
            rel)]
      (if (seq mismatches)
        (do (doseq [m mismatches] (println (str "  mismatch: " m))) (System/exit 1))
        (println (str (name pkg-name) ": ok"))))))
