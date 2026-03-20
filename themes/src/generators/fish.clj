(ns generators.fish
  (:require [clojure.string :as str]))

;; Ordered keys — determines output order; names map directly to fish variable names.
;; Values starting with "#" get single-quoted; everything else is passed literal.
(def ^:private var-order
  [:fish/fish-color-autosuggestion
   :fish/fish-color-cancel
   :fish/fish-color-command
   :fish/fish-color-comment
   :fish/fish-color-cwd
   :fish/fish-color-cwd-root
   :fish/fish-color-end
   :fish/fish-color-error
   :fish/fish-color-escape
   :fish/fish-color-history-current
   :fish/fish-color-host
   :fish/fish-color-host-remote
   :fish/fish-color-normal
   :fish/fish-color-operator
   :fish/fish-color-param
   :fish/fish-color-quote
   :fish/fish-color-redirection
   :fish/fish-color-search-match
   :fish/fish-color-selection
   :fish/fish-color-status
   :fish/fish-color-user
   :fish/fish-color-valid-path
   :fish/fish-pager-color-completion
   :fish/fish-pager-color-description
   :fish/fish-pager-color-prefix
   :fish/fish-pager-color-progress
   :fish/fish-pager-color-selected-background])

(defn- fish-var [k]
  (str/replace (name k) "-" "_"))

(defn- fish-line [k v]
  ;; Hex colors get quoted; fish literals (--bold, -r, normal, compound strings) do not
  (if (str/starts-with? v "#")
    (str "set -U " (fish-var k) " '" v "'")
    (str "set -U " (fish-var k) " " v)))

(defn generate [theme-name cm]
  (str "#!/usr/bin/env fish\n"
       "# Generated from " theme-name " — do not edit\n"
       "# Run once to set fish universal color variables.\n\n"
       (str/join "\n" (map #(fish-line % (cm %)) var-order))
       "\n"))
