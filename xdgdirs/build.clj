(require '[babashka.fs :as bfs])

(defn post-install [_ctx]
  (doseq [dir ["desktop" "downloads" "templates" "public"
               "documents" "music" "pictures" "videos"]]
    (bfs/create-dirs (fs/home "junk/xdg" dir))))
