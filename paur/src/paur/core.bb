(ns paur.core
  (:require [paur.deps      :as deps]
            [paur.deploy    :as deploy]
            [paur.fs        :as fs]
            [babashka.cli   :as cli]
            [clojure.java.io :as io]
            [clojure.string  :as str]))

(def cli-spec
  {:force {:coerce :boolean :alias :f :desc "Force remove orphans and overwrite foreign files without prompting"}
   :fail  {:coerce :boolean         :desc "Fail immediately on orphans or foreign file conflicts"}})

(defn usage []
  (println "Usage: paur {up|build|install|down|diff|list|verify} [package...]")
  (System/exit 1))

(defn- print-error [e]
  (println (str "  ✗  " (ex-message e)))
  (when (instance? clojure.lang.ExceptionInfo e)
    (let [data (ex-data e)]
      (when (seq data)
        (println (str "     " (pr-str data))))))
  (loop [cause (ex-cause e)]
    (when cause
      (println (str "     caused by: " (ex-message cause)))
      (recur (ex-cause cause)))))

(defn resolve-packages [pkg-args]
  (->> pkg-args
       (map keyword)
       (filter (fn [p]
                 (if (deps/exists? p)
                   true
                   (do (binding [*out* *err*]
                         (println (str "Warning: package not found: " (name p))))
                       false))))
       distinct
       vec))

(defn run-up [pkgs force? fail?]
  (let [resolved (if (empty? pkgs)
                   (deps/list-deployed)
                   (resolve-packages pkgs))
        _        (when (empty? resolved)
                   (println "No packages to process.")
                   (System/exit 0))
        sorted   (deps/toposort (deps/closure resolved))
        log-path (str (fs/deployed-root) "/last-run.log")
        notes    (atom [])
        quiet?   (System/getenv "PAUR_QUIET")]
    (io/make-parents log-path)
    (with-open [log (io/writer log-path)]
      (doseq [pkg sorted]
        (print (format "  %-16s" (name pkg)))
        (flush)
        (binding [fs/*log* log]
          (try
            (deploy/build pkg)
            (let [post (deploy/install pkg force? fail?)]
              (println "  ✓")
              (when (seq post)
                (swap! notes conj [pkg post])))
            (catch Exception e
              (println)
              (print-error e)
              (System/exit 1))))))
    (when (and (seq @notes) (not quiet?))
      (println "\nPost-install notes:")
      (doseq [[pkg text] @notes]
        (println (str "  " (name pkg) ":"))
        (doseq [line (str/split-lines text)]
          (println (str "    " line)))))
    (println (str "\nLog: " log-path))))

(defn run-build [pkgs]
  (let [sorted   (deps/toposort (deps/closure (resolve-packages pkgs)))
        log-path (str (fs/deployed-root) "/last-run.log")]
    (io/make-parents log-path)
    (with-open [log (io/writer log-path)]
      (doseq [pkg sorted]
        (print (format "  %-16s" (name pkg)))
        (flush)
        (binding [fs/*log* log]
          (try
            (deploy/build pkg)
            (println "  ✓")
            (catch Exception e
              (println)
              (print-error e)
              (System/exit 1))))))
    (println (str "\nLog: " log-path))))

(defn run-install [pkgs force? fail?]
  (let [sorted   (deps/toposort (deps/closure (resolve-packages pkgs)))
        log-path (str (fs/deployed-root) "/last-run.log")
        notes    (atom [])]
    (io/make-parents log-path)
    (with-open [log (io/writer log-path)]
      (doseq [pkg sorted]
        (print (format "  %-16s" (name pkg)))
        (flush)
        (binding [fs/*log* log]
          (try
            (let [post (deploy/install pkg force? fail?)]
              (println "  ✓")
              (when (seq post)
                (swap! notes conj [pkg post])))
            (catch Exception e
              (println)
              (print-error e)
              (System/exit 1))))))
    (when (seq @notes)
      (println "\nPost-install notes:")
      (doseq [[pkg text] @notes]
        (println (str "  " (name pkg) ":"))
        (doseq [line (str/split-lines text)]
          (println (str "    " line)))))
    (println (str "\nLog: " log-path))))

(defn run-down [pkgs]
  (doseq [pkg (resolve-packages pkgs)]
    (deploy/uninstall pkg)))

(defn run-diff [pkgs]
  (doseq [pkg (resolve-packages pkgs)]
    (when (> (count pkgs) 1)
      (println (str "==> Diff for " (name pkg))))
    (deploy/diff pkg)))

(defn run-verify [pkgs]
  (doseq [pkg (resolve-packages pkgs)]
    (when (> (count pkgs) 1)
      (println (str "==> Verifying " (name pkg))))
    (deploy/verify pkg)))

(try
  (let [[cmd & args] *command-line-args*
        parsed        (cli/parse-args args {:spec cli-spec})
        force?        (get-in parsed [:opts :force])
        fail?         (get-in parsed [:opts :fail])
        pkgs          (:args  parsed [])]
    (case cmd
      "up"      (run-up pkgs force? fail?)
      "build"   (if (empty? pkgs) (usage) (run-build pkgs))
      "install" (if (empty? pkgs) (usage) (run-install pkgs force? fail?))
      "down"    (if (empty? pkgs) (usage) (run-down pkgs))
      "diff"    (if (empty? pkgs) (usage) (run-diff pkgs))
      "list"    (doseq [p (deps/list-deployed)] (println (name p)))
      "verify"  (if (empty? pkgs) (usage) (run-verify pkgs))
      (usage)))
  (catch clojure.lang.ExceptionInfo e
    (binding [*out* *err*]
      (println (str "error: " (ex-message e))))
    (System/exit 1)))
