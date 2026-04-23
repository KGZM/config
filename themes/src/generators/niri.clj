(ns generators.niri
  (:require [clojure.string :as str]))

;; ── KDL renderer ─────────────────────────────────────────────────────────────

(defn- node
  "A KDL node with an optional single value."
  ([n]   {:n n})
  ([n v] {:n n :v v}))

(defn- block
  "A KDL node whose body is child nodes."
  [n & children]
  {:n n :children (vec children)})

(defn- kdl-val [v]
  (cond
    (string? v)  (str "\"" v "\"")
    (boolean? v) (str v)
    :else         (str v)))

(defn- render-nodes [nodes indent]
  (str/join "\n"
            (map (fn [{:keys [n v children]}]
                   (let [pad (str/join (repeat indent "    "))]
                     (cond
                       children
                       (str pad n " {\n"
                            (render-nodes children (inc indent))
                            "\n" pad "}")

                       (some? v)
                       (str pad n " " (kdl-val v))

                       :else
                       (str pad n))))
                 nodes)))

(defn render
  "Render a sequence of top-level KDL nodes to a string."
  [nodes]
  (render-nodes nodes 0))

;; ── Niri color config ─────────────────────────────────────────────────────────

(defn generate
  "Returns a niri colors.kdl include snippet from the niri color-map output."
  [theme-name {:niri/keys [focus-active focus-inactive urgent]}]
  (str (str "// Generated from " theme-name " — do not edit\n\n")
       (render
        [(block "focus-ring"
                (node "width" 1)
                (node "active-color" focus-active)
                (node "inactive-color" focus-inactive))
         (block "border"
                (node "off")
                (node "width" 4)
                (node "active-color" focus-active)
                (node "inactive-color" focus-inactive)
                (node "urgent-color" urgent))])
       "\n"))
