(ns generators.theme-env
  (:require [clojure.string :as str]))

(defn generate
  "Returns a POSIX sh script exporting THEME_* env vars.
  color-map is the fully resolved map containing :theme-env namespaced keys."
  [theme-name cm]
  (let [pairs   (filter #(= "theme-env" (namespace (first %))) cm)
        lines   (map (fn [[k v]] (when v (str (name k) "=\"" v "\""))) pairs)
        lines   (remove nil? lines)
        exports (str "export " (str/join " \\\n       " (map #(name (first %)) (filter #(second %) pairs))))]
    (str "# Generated from " theme-name " — do not edit\n"
         "# Source this file to get THEME_* color variables in any shell or python subprocess.\n"
         "# Usage: source ~/.config/theme-env.sh\n"
         "#        python: os.environ.get(\"THEME_KEYWORD\", \"#51afef\")\n\n"
         (str/join "\n" lines)
         "\n\n"
         exports "\n")))
