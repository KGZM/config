(ns paur.deps
  (:require [babashka.fs    :as bfs]
            [clojure.edn    :as edn]
            [paur.fs        :as fs]))

;; ── Registry ──────────────────────────────────────────────────────────────────

(def registry
  "Map of keyword → relative dir path, loaded once from packages.edn."
  (edn/read-string (slurp (str (bfs/path fs/config-root "packages.edn")))))

(defn pkg-dir
  "Absolute path to a package's source directory."
  [pkg]
  (if-let [rel (get registry pkg)]
    (bfs/path fs/config-root rel)
    (throw (ex-info (str "Unknown package: " (name pkg)) {:package pkg}))))

(defn discover  [] (vec (sort (keys registry))))
(defn exists?  [pkg] (contains? registry pkg))

;; ── Metadata (no hook evaluation) ────────────────────────────────────────────

(defn- read-meta
  "Read :depends from a package.clj without evaluating hooks."
  [pkg]
  (let [path   (str (bfs/path (pkg-dir pkg) "package.clj"))
        reader (java.io.PushbackReader. (java.io.StringReader. (slurp path)))
        forms  (loop [acc []]
                 (let [f (read reader false ::eof)]
                   (if (= f ::eof) acc (recur (conj acc f)))))
        mf     (first (filter #(and (list? %)
                                    (symbol? (first %))
                                    (= "manifest" (name (first %))))
                               forms))]
    (if mf
      (let [opts (->> (nnext mf)
                      (partition 2)
                      (take-while #(keyword? (first %)))
                      (map vec)
                      (into {}))]
        {:depends (get opts :depends [])})
      {:depends []})))

(defn get-depends [pkg] (:depends (read-meta pkg)))

;; ── Transitive closure ────────────────────────────────────────────────────────

(defn closure
  "Return the full set of packages including transitive dependencies."
  [pkg-names]
  (loop [to-visit (set pkg-names)
         visited  #{}]
    (if (empty? to-visit)
      visited
      (let [pkg      (first to-visit)
            deps     (get-depends pkg)
            new-deps (remove visited deps)]
        (recur (-> to-visit (disj pkg) (into new-deps))
               (conj visited pkg))))))

;; ── Topological sort (Kahn's algorithm) ──────────────────────────────────────

(defn toposort
  "Return packages in dependency order (dependencies first). Throws on cycles."
  [pkg-names]
  (let [pkgs   (set pkg-names)
        deps   (into {} (map (fn [p] [p (filterv pkgs (get-depends p))]) pkgs))
        in-deg (into {} (map (fn [p] [p (count (get deps p))]) pkgs))
        queue  (into clojure.lang.PersistentQueue/EMPTY
                     (keep #(when (zero? (val %)) (key %)) in-deg))]
    (loop [queue  queue
           in-deg in-deg
           result []]
      (if (empty? queue)
        (if (= (count result) (count pkgs))
          result
          (throw (ex-info "Cycle detected in package dependencies"
                          {:packages pkgs :resolved result})))
        (let [pkg        (peek queue)
              queue      (pop queue)
              result     (conj result pkg)
              dependents (filter (fn [p] (some #{pkg} (get deps p))) pkgs)
              [queue in-deg]
              (reduce (fn [[q d] dep]
                        (let [n (dec (get d dep))]
                          (if (zero? n)
                            [(conj q dep) (assoc d dep n)]
                            [q (assoc d dep n)])))
                      [queue in-deg]
                      dependents)]
          (recur queue in-deg result))))))

;; ── Deployed package list ─────────────────────────────────────────────────────

(defn list-deployed
  "List currently deployed package names as keywords."
  []
  (let [d (fs/deployed-root)]
    (if (bfs/exists? d)
      (->> (bfs/list-dir d)
           (filter bfs/directory?)
           (map #(keyword (str (bfs/file-name %))))
           sort
           vec)
      [])))
