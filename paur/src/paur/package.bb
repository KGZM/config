(ns paur.package)

;; ── Manifest macro ────────────────────────────────────────────────────────────

(defmacro manifest
  "Define a package manifest. Returns a package map.

  Usage:
    (p/manifest :scroll
      :depends [:themes]
      :tags    [:wm :wayland]

      (prereq [ctx] ...)
      (prepare [ctx] ...)
      (stage [ctx] ...)
      (post-install [ctx] ...))"
  [pkg-name & forms]
  (let [known-hooks  '#{prereq prepare stage
                        pre-install post-install
                        pre-uninstall post-uninstall}
        [opts hooks] (loop [remaining forms
                            opts      []]
                       (if (and (seq remaining)
                                (keyword? (first remaining)))
                         (recur (nnext remaining)
                                (conj opts (first remaining) (second remaining)))
                         [opts remaining]))
        hook-map     (into {}
                       (for [[hook-name args & body] hooks]
                         (do
                           (when-not (known-hooks hook-name)
                             (throw (ex-info (str "Unknown hook: " hook-name)
                                             {:hook hook-name :package pkg-name})))
                           [(keyword hook-name) `(fn ~args ~@body)])))]
    `(hash-map :name ~pkg-name ~@opts :hooks ~hook-map)))

(defn fail
  "Abort the build with an error message."
  [msg]
  (binding [*out* *err*]
    (println (str "error: " msg)))
  (System/exit 1))

;; ── Loading ───────────────────────────────────────────────────────────────────

(defn load-package
  "Evaluate a package.clj and return its package map."
  [pkg-dir pkg-name]
  (let [path (str pkg-dir "/package.clj")]
    (when-not (.exists (java.io.File. path))
      (throw (ex-info (str "package.clj not found: " path)
                      {:package pkg-name :path path})))
    (let [result (load-file path)]
      (when-not (and (map? result) (contains? result :name))
        (throw (ex-info (str "package.clj did not return a package map: " pkg-name)
                        {:package pkg-name :result result})))
      result)))

;; ── Hook dispatch ─────────────────────────────────────────────────────────────

(defn run-hook
  "Run a named hook with ctx. No-ops silently if the hook isn't defined."
  [pkg ctx hook]
  (when-let [f (get-in pkg [:hooks hook])]
    (f ctx)))

(defn run-hook!
  "Run a named hook, throwing if it returns falsy. For prereq."
  [pkg ctx hook]
  (when-let [f (get-in pkg [:hooks hook])]
    (let [result (f ctx)]
      (when-not result
        (throw (ex-info (str (name hook) " hook failed for " (:name pkg))
                        {:hook hook :package (:name pkg)})))
      result)))
