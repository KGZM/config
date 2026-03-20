(ns mako
  (:require [paur.fs        :as fs]
            [paur.package   :as p]
            [clojure.edn    :as edn]
            [clojure.string :as str]))

(defn- hex [theme role]
  (get theme role "#000000"))

(defn- generate [theme-name theme fonts]
  (let [c  #(str (hex theme %) "ff")   ;; opaque #rrggbbaa
        c% #(str (hex theme %1) (format "%02x" (Math/round (* %2 255.0))))]
    (str "# Generated from " theme-name " — do not edit\n\n"
         "font=" (:family fonts) " " (:size fonts) "\n\n"
         "# ── Layout ─────────────────────────────────────────────────────────────────\n"
         "width=360\n"
         "height=120\n"
         "anchor=top-right\n"
         "layer=overlay\n"
         "outer-margin=10\n"
         "margin=6\n"
         "padding=10,14\n"
         "border-size=2\n"
         "border-radius=4\n\n"
         "# ── Behaviour ───────────────────────────────────────────────────────────────\n"
         "default-timeout=6000\n"
         "ignore-timeout=0\n"
         "max-visible=5\n"
         "sort=-time\n"
         "group-by=app-name,summary\n\n"
         "# ── Icons ───────────────────────────────────────────────────────────────────\n"
         "icons=1\n"
         "max-icon-size=32\n"
         "icon-location=left\n"
         "icon-border-radius=2\n\n"
         "# ── Default colours ─────────────────────────────────────────────────────────\n"
         "background-color=" (c :bg-alt) "\n"
         "text-color="       (c :fg) "\n"
         "border-color="     (c :ui/border-inactive) "\n"
         "progress-color=over " (c% :ui/selection-bg 0.6) "\n\n"
         "# ── Urgency: low ────────────────────────────────────────────────────────────\n"
         "[urgency=low]\n"
         "background-color=" (c :bg) "\n"
         "text-color="       (c :fg-alt) "\n"
         "border-color="     (c :ui/border-inactive) "\n"
         "default-timeout=4000\n\n"
         "# ── Urgency: normal (default, restated for clarity) ─────────────────────────\n"
         "[urgency=normal]\n"
         "background-color=" (c :bg-alt) "\n"
         "text-color="       (c :fg) "\n"
         "border-color="     (c :ui/border-focus) "\n\n"
         "# ── Urgency: critical ───────────────────────────────────────────────────────\n"
         "[urgency=critical]\n"
         "background-color=" (c :bg-alt) "\n"
         "text-color="       (c :fg) "\n"
         "border-color="     (c :ui/error) "\n"
         "default-timeout=0\n\n"
         "# ── Grouped ─────────────────────────────────────────────────────────────────\n"
         "[grouped]\n"
         "format=(%g) <b>%s</b>\\n%b\n"
         "invisible=1\n\n"
         "[group-index=0]\n"
         "invisible=0\n")))

(p/manifest :mako
  :depends [:themes]

  (prepare [ctx]
    (let [theme-name (str/replace (or (System/getenv "THEME") "doom-one") #"^doom-" "")
          theme      (edn/read-string
                       (slurp (str (fs/resolve-spec ctx [:themes/build "theme.edn"]))))
          fonts      {:family (:font/terminal-family theme)
                      :size   (:font/size theme)}]
      (spit (str (fs/build ctx "config"))
            (generate theme-name theme fonts))))

  (stage [ctx]
    (fs/put (fs/build ctx "config") (fs/stage ctx ".config/mako/config")))

  (post-install [ctx]
    (when-not (fs/which "mako")
      (println "warning: mako not found in PATH — install it to use this config"))
    (println "mako config deployed — restart mako to apply:")
    (println "  makoctl reload")))
