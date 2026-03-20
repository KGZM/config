(ns generators.fzf
  (:require [clojure.string :as str]))

;; Groups of color-map keys. FZF option names are identical to (name k).
;; Each group becomes one --color= line.
(def ^:private color-groups
  [[:fzf/fg  :fzf/bg  :fzf/hl]
   [:fzf/fg+ :fzf/bg+ :fzf/hl+]
   [:fzf/info :fzf/prompt :fzf/pointer]
   [:fzf/marker :fzf/spinner :fzf/header]
   [:fzf/border :fzf/separator :fzf/gutter]])

(defn- fzf-name [k] (name k))

(defn- render-group [cm group]
  (str "--color=" (str/join "," (map #(str (fzf-name %) ":" (cm %)) group))))

(defn generate [theme-name cm]
  (str "# Generated from " theme-name " — do not edit\n"
       "set -gx FZF_DEFAULT_OPTS \"$FZF_DEFAULT_OPTS \\\n"
       (str/join " \\\n" (map #(str "  " (render-group cm %)) color-groups))
       "\"\n"))
