#!/usr/bin/env bb
(ns extract-palette
  (:require [clojure.string :as str]
            [clojure.java.io :as io]))

;; ── Color math ────────────────────────────────────────────────────────────────

(defn hex->rgb [h]
  (let [h (str/replace (or h "") #"^#" "")]
    (when (= 6 (count h))
      [(Integer/parseInt (subs h 0 2) 16)
       (Integer/parseInt (subs h 2 4) 16)
       (Integer/parseInt (subs h 4 6) 16)])))

(defn rgb->hex [[r g b]]
  (format "#%02x%02x%02x"
          (max 0 (min 255 (Math/round (double r))))
          (max 0 (min 255 (Math/round (double g))))
          (max 0 (min 255 (Math/round (double b))))))

(defn doom-darken  [h a] (when-let [c (hex->rgb h)] (rgb->hex (map #(* % (- 1.0 a)) c))))
(defn doom-lighten [h a] (when-let [c (hex->rgb h)] (rgb->hex (map #(+ % (* (- 255 %) a)) c))))
(defn doom-blend   [h1 h2 a]
  (when-let [c1 (hex->rgb h1)]
    (when-let [c2 (hex->rgb h2)]
      (rgb->hex (map #(+ (* %1 a) (* %2 (- 1 a))) c1 c2)))))

;; ── Tokenizer ─────────────────────────────────────────────────────────────────

(def re-comments   (re-pattern ";;[^\n]*"))
(def re-specials   (re-pattern "[`',@]"))
(def re-tokens     (re-pattern "\"[^\"]*\"|[()]|-?\\d+\\.?\\d*|[^\\s()\"]+"))

(defn tokenize [text]
  (->> text
       (#(str/replace % re-comments ""))   ;; strip line comments
       (#(str/replace % ",@" " "))         ;; drop unquote-splice first
       (#(str/replace % re-specials " "))  ;; drop quote/quasiquote/unquote/reader-macros
       (re-seq re-tokens)                  ;; tokenize
       vec))

;; ── Parser ────────────────────────────────────────────────────────────────────

(defn parse-tokens [tokens]
  (let [pos (atom 0)]
    (letfn [(peek-tok [] (nth tokens @pos nil))
            (consume  [] (let [t (nth tokens @pos nil)] (swap! pos inc) t))
            (read-form []
              (let [t (consume)]
                (cond
                  (nil? t)    ::eof
                  (= t "(")   (read-list)
                  (= t ")")   ::end
                  ;; string literal
                  (str/starts-with? t "\"")
                  (subs t 1 (dec (count t)))
                  ;; number
                  (re-matches #"-?\d+\.?\d*" t)
                  (if (str/includes? t ".") (Double/parseDouble t) (Long/parseLong t))
                  ;; symbol
                  :else (symbol t))))
            (read-list []
              (loop [acc []]
                (let [f (read-form)]
                  (cond
                    (= f ::end) acc
                    (= f ::eof) acc
                    :else       (recur (conj acc f))))))]
      (loop [forms []]
        (let [f (read-form)]
          (if (#{::eof ::end} f)
            forms
            (recur (conj forms f))))))))

;; ── Evaluator ─────────────────────────────────────────────────────────────────
;; All boolean theme flags (brighter-modeline etc.) are treated as nil/false.
;; For any form we can't resolve, fall back to the first symbol we recognise in env.

(defn eval-num [form env]
  (cond
    (number? form) form
    (sequential? form)
    (let [[head & args] form]
      (condp = head
        'if   (eval-num (nth args 2 nil) env)
        'when nil
        nil))
    :else nil))

(defn eval-color [form env]
  (cond
    (nil? form)    nil
    (string? form) (when (str/starts-with? form "#") form)
    (number? form) nil
    (symbol? form) (get env form)
    (sequential? form)
    (let [[head & args] form]
      (condp = head
        'doom-darken  (doom-darken  (eval-color (first args) env) (second args))
        'doom-lighten (doom-lighten (eval-color (first args) env) (second args))
        'doom-blend   (doom-blend   (eval-color (first args) env)
                                    (eval-color (second args) env)
                                    (eval-num (nth args 2) env))
        ;; color triple — first element is the GUI hex string
        nil           (eval-color (first form) env)
        ;; if: all booleans are nil, always take false branch
        'if           (eval-color (nth args 2 nil) env)
        'when         nil
        'unless       (eval-color (first args) env)
        'car          (eval-color (first args) env)
        'cdr          nil
        'quote        nil
        'unspecified  nil
        ;; string head = first element of a color triple
        (when (string? head) (eval-color head env))))
    :else nil))

;; ── Theme extraction ──────────────────────────────────────────────────────────

(defn binding-list? [form]
  ;; A binding list is a sequential where most children are (symbol ...) pairs
  (and (sequential? form)
       (> (count form) 3)
       (let [syms (filter #(and (sequential? %) (symbol? (first %))) form)]
         (> (count syms) (/ (count form) 2)))))

(defn extract-theme [file]
  (let [text   (slurp file)
        tokens (vec (tokenize text))
        forms  (parse-tokens tokens)
        ddt    (first (filter #(and (sequential? %)
                                    (= (first %) 'def-doom-theme)) forms))
        bindings (first (filter binding-list? (rest ddt)))]
    (when bindings
      (reduce (fn [env binding]
                (when (sequential? binding)
                  (let [sym      (first binding)
                        val-form (second binding)
                        hex      (eval-color val-form env)]
                    (if (and (symbol? sym) hex)
                      (assoc env sym hex)
                      env))))
              {}
              bindings))))

;; ── Analysis ──────────────────────────────────────────────────────────────────

(defn -main [& files]
  (let [themes    (into (sorted-map)
                        (for [f files]
                          (let [name (-> f io/file .getName
                                         (str/replace #"-theme\.el$" ""))
                                env  (or (extract-theme f) {})]
                            [name env])))
        n         (count themes)
        var-counts (->> (vals themes)
                        (mapcat keys)
                        frequencies
                        (sort-by (fn [[k v]] [(- v) (str k)])))]

    (println (str "Analysed " n " themes\n"))

    ;; Per-theme resolved colors
    (doseq [[name env] themes]
      (println (str "=== " name " ==="))
      (doseq [[k v] (sort-by key env)]
        (println (format "  %-32s %s" k v)))
      (println))

    ;; Variable coverage table
    (println "=== VARIABLE COVERAGE ===")
    (println (format "  %5s  %s" "n" "variable"))
    (doseq [[v cnt] var-counts]
      (println (format "  %3d/%-3d  %s" cnt n v)))))

(defn debug-theme [file]
  (let [text   (slurp file)
        tokens (tokenize text)
        forms  (parse-tokens tokens)
        ddt    (first (filter #(and (sequential? %) (= (first %) 'def-doom-theme)) forms))]
    (println "tokens:" (count tokens))
    (println "top-level forms:" (count forms))
    (println "ddt found:" (some? ddt) "len:" (count ddt))
    (doseq [[i child] (map-indexed vector ddt)]
      (println " " i
               (if (sequential? child)
                 (str "[seq len=" (count child) " first=" (first child) "]")
                 child)))
    (let [bl (first (filter binding-list? (rest ddt)))]
      (println "binding-list found:" (some? bl) "len:" (count bl))
      (when bl (println "first 3 bindings:" (take 3 bl))))))

(if (= (first *command-line-args*) "--debug")
  (debug-theme (second *command-line-args*))
  (apply -main *command-line-args*))
