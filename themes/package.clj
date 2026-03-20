;; Add themes/src to classpath before ns so theme namespaces can be required.
(require '[babashka.classpath :as cp])
(cp/add-classpath (str (System/getenv "PAUR_CONFIG_ROOT") "/themes/src"))

(ns themes
  (:require [paur.fs           :as fs]
            [paur.package      :as p]
            [babashka.fs       :as bfs]
            [clojure.string    :as str]
            [clojure.edn       :as edn]
            ;; Theme pipeline
            [theme-core        :as tc]
            [theme-schema      :as ts]
            ;; Color maps
            [color-maps.kitty        :as cm-kitty]
            [color-maps.scroll       :as cm-scroll]
            [color-maps.fzf          :as cm-fzf]
            [color-maps.fish         :as cm-fish]
            [color-maps.wezterm      :as cm-wezterm]
            [color-maps.theme-env    :as cm-env]
            [color-maps.nvim         :as cm-nvim]
            [color-maps.waybar       :as cm-waybar]
            [color-maps.qutebrowser  :as cm-qute]
            [color-maps.emacs        :as cm-emacs]
            [color-maps.ls-colors    :as cm-ls]
            [color-maps.foot         :as cm-foot]
            ;; Generators
            [generators.kitty              :as gen-kitty]
            [generators.scroll             :as gen-scroll]
            [generators.fzf                :as gen-fzf]
            [generators.fish               :as gen-fish]
            [generators.wezterm            :as gen-wezterm]
            [generators.theme-env          :as gen-env]
            [generators.nvim               :as gen-nvim]
            [generators.waybar             :as gen-waybar]
            [generators.qutebrowser        :as gen-qute]
            [generators.qutebrowser-user-css :as gen-qute-css]
            [generators.emacs               :as gen-emacs]
            [generators.ls-colors           :as gen-ls]
            [generators.foot                :as gen-foot]))

;; ── Helpers ───────────────────────────────────────────────────────────────────

(defn- theme-dir []
  (str (System/getenv "PAUR_CONFIG_ROOT") "/themes/src/palettes"))

(defn- theme-name []
  ;; Strip "doom-" prefix for backwards compat with THEME=doom-one etc.
  (str/replace (or (System/getenv "THEME") "doom-one") #"^doom-" ""))

(defn- available-themes []
  (->> (bfs/glob (theme-dir) "*.edn")
       (map #(edn/read-string (slurp (str %))))
       (map (fn [t] [(get t :metadata.theme/name) t]))
       (into {})))


(defn- spit-build [ctx filename content]
  (let [path (fs/build ctx filename)]
    (bfs/create-dirs (bfs/parent path))
    (spit (str path) content)))

;; ── Manifest ──────────────────────────────────────────────────────────────────

(p/manifest :themes
  (prereq [ctx]
    (let [name   (theme-name)
          themes (available-themes)]
      (when-not (get themes name)
        (p/fail (str "Unknown theme: " name
                     "\nAvailable: " (str/join ", " (sort (keys themes)))))))
    true)

  (prepare [ctx]
    (let [name     (theme-name)
          themes   (available-themes)
          palette  (get themes name)
          app-color-maps (merge cm-kitty/color-map
                                cm-scroll/color-map
                                cm-fzf/color-map
                                cm-fish/color-map
                                cm-wezterm/color-map
                                cm-env/color-map
                                cm-nvim/color-map
                                cm-waybar/color-map
                                cm-qute/color-map
                                cm-emacs/color-map
                                cm-ls/color-map
                                cm-foot/color-map)
          resolved (tc/resolve-theme ts/defaults app-color-maps palette)
          r        (tc/resolver resolved)]
      ;; theme.edn — resolved UI map for runtime consumption (scroll-which-key etc.)
      ;; We pass the whole resolved map now.
      (spit-build ctx "theme.edn" (pr-str resolved))
      ;; Per-app configs (live in build dir; consumed by dependent packages)
      (spit-build ctx "kitty.conf"             (gen-kitty/generate       name resolved))
      (spit-build ctx "kitty-fonts.conf"      (gen-kitty/generate-fonts name resolved))
      (spit-build ctx "scroll-colors.conf"    (gen-scroll/generate   name resolved))
      (spit-build ctx "fzf-colors.fish"       (gen-fzf/generate      name resolved))
      (spit-build ctx "fish-theme.fish"       (gen-fish/generate     name resolved))
      (spit-build ctx "wezterm.lua"           (gen-wezterm/generate  name resolved))
      (spit-build ctx "theme-env.sh"          (gen-env/generate      name resolved))
      (spit-build ctx "nvim-colors.lua"       (gen-nvim/generate     name resolved))
      (spit-build ctx "waybar.css"            (gen-waybar/generate   name resolved))
      (spit-build ctx "qutebrowser-colors.py" (gen-qute/generate     name resolved))
      (spit-build ctx "qutebrowser-user.css"  (gen-qute-css/generate name resolved))
      (let [sym (gen-emacs/theme-sym name resolved)]
        (spit-build ctx (str sym "-theme.el")   (gen-emacs/generate name resolved))
        (spit-build ctx "current-theme.el"      (gen-emacs/generate-current-theme name resolved)))
      (spit-build ctx "ls-colors.fish"          (gen-ls/generate    name resolved))
      (spit-build ctx "foot-theme.ini"           (gen-foot/generate  name resolved))))

  (stage [ctx]
    ;; Only the runtime-consumed files are deployed by :themes itself;
    ;; all other generated configs are pulled from :themes/build by their respective packages.
    (fs/stage-files ctx
      [[:put [:build "theme.edn"]    [:stage ".config/theme.edn"]]
       [:put [:build "theme-env.sh"] [:stage ".config/theme-env.sh"]]])))
