(ns generators.qutebrowser-user-css
  (:require [clojure.string :as str]))

;; CSS custom properties injected into :root — all with !important.
;; [css-variable-name cm-key]
(def ^:private root-vars
  [["--background"           :qutebrowser/bg]
   ["--background-color"     :qutebrowser/bg]
   ["--bg"                   :qutebrowser/bg]
   ["--bg-color"             :qutebrowser/bg]
   ["--body-bg"              :qutebrowser/bg]
   ["--page-bg"              :qutebrowser/bg]
   ["--canvas-default"       :qutebrowser/bg]
   ["--color-canvas-default" :qutebrowser/bg]
   ["--surface"              :qutebrowser/bg-alt]
   ["--surface-1"            :qutebrowser/bg-alt]
   ["--surface-2"            :qutebrowser/bg-alt]
   ["--color-canvas-subtle"  :qutebrowser/bg-alt]
   ["--card-bg"              :qutebrowser/bg-alt]
   ["--foreground"           :qutebrowser/fg]
   ["--fg"                   :qutebrowser/fg]
   ["--fg-color"             :qutebrowser/fg]
   ["--text"                 :qutebrowser/fg]
   ["--text-color"           :qutebrowser/fg]
   ["--color-fg-default"     :qutebrowser/fg]
   ["--color-text"           :qutebrowser/fg]
   ["--body-color"           :qutebrowser/fg]
   ["--muted"                :qutebrowser/comment]
   ["--text-muted"           :qutebrowser/comment]
   ["--color-fg-muted"       :qutebrowser/comment]
   ["--secondary-text"       :qutebrowser/comment]
   ["--border"               :qutebrowser/border]
   ["--border-color"         :qutebrowser/border]
   ["--divider-color"        :qutebrowser/border]
   ["--color-border-default" :qutebrowser/border]
   ["--color-border-muted"   :qutebrowser/border]
   ["--separator-color"      :qutebrowser/border]
   ["--accent"               :qutebrowser/accent]
   ["--accent-color"         :qutebrowser/accent]
   ["--primary"              :qutebrowser/accent]
   ["--primary-color"        :qutebrowser/accent]
   ["--color-accent-fg"      :qutebrowser/accent]
   ["--link-color"           :qutebrowser/link]
   ["--color-fg-link"        :qutebrowser/link]
   ["--selection-bg"         :qutebrowser/selection]
   ["--highlight-color"      :qutebrowser/isearch-bg]])

;; CSS blocks: {:selector string :props [[css-prop value-or-cm-key] ...]}
;; Value is a keyword (looked up in cm) or a string (literal, used as-is).
;; :important? true adds !important to all values in the block.
(def ^:private blocks
  [{:selector "html"
    :important? true
    :props [[:background-color :qutebrowser/bg]
            [:color            :qutebrowser/fg]
            [:font-family      :font-family]
            [:border-color     :qutebrowser/border]]}

   {:selector "*"
    :important? true
    :props [[:background-color "inherit"]
            [:color            "inherit"]
            [:font-family      "inherit"]
            [:border-radius    "0"]
            [:border-color     :qutebrowser/border]]}

   {:selector "h1, h2, h3, h4, h5, h6"
    :important? true
    :props [[:color :qutebrowser/accent]]}

   {:selector "pre, code, kbd, samp"
    :important? true
    :props [[:background-color :qutebrowser/bg-alt]
            [:color            :qutebrowser/fg]]}

   {:selector "a:link"    :important? true :props [[:color :qutebrowser/link]]}
   {:selector "a:visited" :important? true :props [[:color :qutebrowser/violet]]}
   {:selector "a:hover"   :important? true :props [[:color :qutebrowser/accent]]}
   {:selector "a:active"  :important? true :props [[:color :qutebrowser/selection]]}

   {:selector (str "input:not([type=submit]):not([type=button]):not([type=reset])"
                   "\n    :not([type=image]):not([type=range]):not([type=color])"
                   "\n    :not([type=checkbox]):not([type=radio]),\ntextarea,\nselect")
    :important? true
    :props [[:background-color :qutebrowser/bg-alt]
            [:color            :qutebrowser/fg]
            [:border-width     "1px"]
            [:border-style     "solid"]
            [:border-color     :qutebrowser/border]]}

   {:selector (str "input[type=submit],\ninput[type=button],\ninput[type=reset],\nbutton,"
                   "\n[role=\"button\"], [role=\"tab\"], summary")
    :important? true
    :props [[:background-color :qutebrowser/bg-alt]
            [:color            :qutebrowser/fg]
            [:border-width     "1px"]
            [:border-style     "solid"]
            [:border-color     :qutebrowser/border]]}

   {:selector "input::placeholder,\ntextarea::placeholder"
    :important? true
    :props [[:color   :qutebrowser/comment]
            [:opacity "1"]]}

   {:selector "::selection"
    :important? true
    :props [[:background-color :qutebrowser/selection]
            [:color            :qutebrowser/fg]]}

   {:selector "::-webkit-scrollbar"
    :important? false
    :props [[:width            "8px"]
            [:height           "8px"]
            [:background-color :qutebrowser/bg-alt]]}

   {:selector "::-webkit-scrollbar-thumb"
    :important? false
    :props [[:background-color :qutebrowser/highlight]
            [:border-radius    "4px"]]}

   {:selector "::-webkit-scrollbar-thumb:hover"
    :important? false
    :props [[:background-color :qutebrowser/comment]]}

   {:selector "::-webkit-scrollbar-corner"
    :important? false
    :props [[:background-color :qutebrowser/bg]]}])

(defn- render-value [cm v]
  (cond
    (= v :font-family) (str "'" (cm :font/terminal-family) " " (cm :font/weight) "'")
    (= v :font-size)   (str (cm :font/size) "pt")
    (keyword? v)       (cm v)
    :else              v))

(defn- render-block [cm {:keys [selector props important?]}]
  (str selector " {\n"
       (str/join "\n"
                 (map (fn [[prop v]]
                        (let [val (render-value cm v)
                              imp (if important? " !important" "")]
                          (str "    " (name prop) ": " val imp ";")))
                      props))
       "\n}"))

(defn generate [theme-name cm]
  (str "/* Generated from " theme-name " — do not edit */\n\n"
       ":root {\n"
       "    color-scheme: dark !important;\n"
       "}\n\n"
       ":root {\n"
       (str/join "\n"
                 (map (fn [[var role]]
                        (format "    %-30s %s !important;" var (cm role)))
                      root-vars))
       "\n}\n\n"
       (str/join "\n\n" (map #(render-block cm %) blocks))
       "\n"))
