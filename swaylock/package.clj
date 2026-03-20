(ns swaylock
  (:require [paur.fs        :as fs]
            [paur.package   :as p]
            [clojure.edn    :as edn]
            [clojure.string :as str]))

(defn- hex [theme role]
  ;; Strip "#" — swaylock colors are rrggbbaa (no #)
  (str/replace (get theme role "#000000") "#" ""))

(defn- generate [theme-name theme fonts]
  (let [c #(str (hex theme %) "ff")]
    (str "# Generated from " theme-name " — do not edit\n\n"
         "font=" (:family fonts) "\n"
         "font-size=" (-> fonts :size parse-long (* 4)) "\n\n"
         "indicator-radius=80\n"
         "indicator-thickness=10\n"
         "indicator-idle-visible\n\n"
         "# ── Screen background ─────────────────────────────────────────────────────────\n"
         "color=" (c :bg) "\n\n"
         "# ── Indicator inside ──────────────────────────────────────────────────────────\n"
         "inside-color="       (c :bg-alt) "\n"
         "inside-clear-color=" (c :bg-alt) "\n"
         "inside-ver-color="   (c :bg-alt) "\n"
         "inside-wrong-color=" (c :bg-alt) "\n\n"
         "# ── Ring ──────────────────────────────────────────────────────────────────────\n"
         "ring-color="       (c :ui/selection-bg) "\n"
         "ring-clear-color=" (c :syntax/comment) "\n"
         "ring-ver-color="   (c :ui/success) "\n"
         "ring-wrong-color=" (c :ui/error) "\n\n"
         "# ── Line ──────────────────────────────────────────────────────────────────────\n"
         "separator-color=00000000\n"
         "line-color="       (c :bg) "\n"
         "line-clear-color=" (c :bg) "\n"
         "line-ver-color="   (c :bg) "\n"
         "line-wrong-color=" (c :bg) "\n\n"
         "# ── Key highlights ────────────────────────────────────────────────────────────\n"
         "key-hl-color=" (c :syntax/keyword) "\n"
         "bs-hl-color="  (c :ui/error) "\n\n"
         "# ── Text ──────────────────────────────────────────────────────────────────────\n"
         "text-color="       (c :fg) "\n"
         "text-clear-color=" (c :syntax/comment) "\n"
         "text-ver-color="   (c :ui/success) "\n"
         "text-wrong-color=" (c :ui/error) "\n\n"
         "show-failed-attempts\n")))

(p/manifest :swaylock
  :depends [:themes]

  (prepare [ctx]
    (let [theme-name (str/replace (or (System/getenv "THEME") "doom-one") #"^doom-" "")
          theme      (edn/read-string
                       (slurp (str (fs/resolve-spec ctx [:themes/build "theme.edn"]))))
          fonts      {:family (:font/terminal-family theme)
                      :size   (:font/size theme)}]
      (spit (str (fs/build ctx "swaylock.conf"))
            (generate theme-name theme fonts))))

  (stage [ctx]
    (fs/put (fs/build ctx "swaylock.conf")   (fs/stage ctx ".config/swaylock/config"))
    (fs/put (fs/src ctx "swayidle.service")  (fs/stage ctx ".config/systemd/user/swayidle.service")))

  (post-install [ctx]
    (println "swayidle.service deployed — wire it to your compositor:")
    (println "  systemctl --user add-wants <compositor>.service swayidle.service")))
