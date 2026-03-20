(ns generators.nvim
  (:require [clojure.string :as str]))

(defn- attrs->lua [attrs]
  (let [parts (cond-> []
                (:fg attrs)          (conj (str "fg = \"" (:fg attrs) "\""))
                (:bg attrs)          (conj (str "bg = \"" (:bg attrs) "\""))
                (:sp attrs)          (conj (str "sp = \"" (:sp attrs) "\""))
                (:link attrs)        (conj (str "link = \"" (:link attrs) "\""))
                (:bold attrs)        (conj "bold = true")
                (:italic attrs)      (conj "italic = true")
                (:underline attrs)   (conj "underline = true")
                (:undercurl attrs)   (conj "undercurl = true")
                (:strikethrough attrs) (conj "strikethrough = true"))]
    (str "{ " (str/join ", " parts) " }")))

(defn generate
  "Returns a Lua colorscheme string from the resolved cm map."
  [theme-name cm]
  (let [nvim-keys (filter #(and (namespace %) (str/starts-with? (namespace %) "nvim.")) (keys cm))
        groups    (group-by #(str/replace (subs (namespace %) 5) "_at_" "@") nvim-keys)
        ;; Transform the grouped keys into [group-name attrs-map]
        color-map (map (fn [[group ks]]
                         [group (into {} (map (fn [k] [(keyword (name k)) (cm k)]) ks))])
                       groups)]
    (str "-- Generated from " theme-name " — do not edit\n"
         "vim.cmd(\"hi clear\")\n"
         "if vim.fn.exists(\"syntax_on\") then vim.cmd(\"syntax reset\") end\n"
         "vim.g.colors_name = \"doom\"\n"
         "\n"
         "local hi = vim.api.nvim_set_hl\n"
         "\n"
         (str/join "\n"
                   (map (fn [[group attrs]]
                          (str "hi(0, " (pr-str group) ", " (attrs->lua attrs) ")"))
                        color-map))
         "\n")))
