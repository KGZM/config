(ns theme-core
  (:require [clojure.string :as str]))

;; ── Hex ↔ RGB ──────────────────────────────────────────────────────────────────

(defn hex->rgb [hex]
  (let [h (str/replace hex #"^#" "")]
    [(Integer/parseInt (subs h 0 2) 16)
     (Integer/parseInt (subs h 2 4) 16)
     (Integer/parseInt (subs h 4 6) 16)]))

(defn rgb->hex [[r g b]]
  (format "#%02x%02x%02x"
          (max 0 (min 255 (int (Math/round (double r)))))
          (max 0 (min 255 (int (Math/round (double g)))))
          (max 0 (min 255 (int (Math/round (double b)))))))

;; ── RGB ↔ HSL ──────────────────────────────────────────────────────────────────
;; H ∈ [0, 360)   S ∈ [0, 1]   L ∈ [0, 1]

(defn rgb->hsl [[r g b]]
  (let [r     (/ r 255.0) g (/ g 255.0) b (/ b 255.0)
        cmax  (max r g b)
        cmin  (min r g b)
        delta (- cmax cmin)
        l     (/ (+ cmax cmin) 2.0)
        s     (if (zero? delta) 0.0
                (/ delta (- 1.0 (Math/abs (- (* 2.0 l) 1.0)))))
        h     (if (zero? delta) 0.0
                (* 60.0 (cond
                          (= cmax r) (mod (/ (- g b) delta) 6.0)
                          (= cmax g) (+ (/ (- b r) delta) 2.0)
                          :else      (+ (/ (- r g) delta) 4.0))))]
    [h s l]))

(defn hsl->rgb [[h s l]]
  (if (zero? s)
    (let [v (int (Math/round (* l 255.0)))]
      [v v v])
    (let [c (* (- 1.0 (Math/abs (- (* 2.0 l) 1.0))) s)
          x (* c (- 1.0 (Math/abs (- (mod (/ h 60.0) 2.0) 1.0))))
          m (- l (/ c 2.0))
          [r' g' b'] (cond
                       (< h  60) [c x 0]
                       (< h 120) [x c 0]
                       (< h 180) [0 c x]
                       (< h 240) [0 x c]
                       (< h 300) [x 0 c]
                       :else     [c 0 x])]
      (mapv #(max 0 (min 255 (int (Math/round (* 255.0 (+ % m))))))
            [r' g' b']))))

;; ── Color math on hex strings ──────────────────────────────────────────────────

(defn- clamp01 [x] (max 0.0 (min 1.0 (double x))))

(defn mix-hex
  "Linear interpolation between a and b. t=0 → a, t=1 → b."
  [a b t]
  (let [[ar ag ab] (hex->rgb a)
        [br bg bb] (hex->rgb b)]
    (rgb->hex [(+ ar (* t (- br ar)))
               (+ ag (* t (- bg ag)))
               (+ ab (* t (- bb ab)))])))

(defn lighten-hex [hex amount]
  (let [[h s l] (rgb->hsl (hex->rgb hex))]
    (rgb->hex (hsl->rgb [h s (clamp01 (+ l amount))]))))

(defn darken-hex [hex amount]
  (let [[h s l] (rgb->hsl (hex->rgb hex))]
    (rgb->hex (hsl->rgb [h s (clamp01 (- l amount))]))))

(defn saturate-hex [hex amount]
  (let [[h s l] (rgb->hsl (hex->rgb hex))]
    (rgb->hex (hsl->rgb [h (clamp01 (+ s amount)) l]))))

(defn desaturate-hex [hex amount]
  (let [[h s l] (rgb->hsl (hex->rgb hex))]
    (rgb->hex (hsl->rgb [h (clamp01 (- s amount)) l]))))

(defn alpha-hex
  "Composite color over base at opacity (0=transparent → base, 1=opaque → color)."
  [color opacity base]
  (mix-hex base color (clamp01 opacity)))

(defn rotate-hue-hex [hex degrees]
  (let [[h s l] (rgb->hsl (hex->rgb hex))]
    (rgb->hex (hsl->rgb [(mod (+ h degrees) 360.0) s l]))))

;; ── Color expression constructors ─────────────────────────────────────────────
;; Return tagged data maps — evaluated lazily by resolve-theme.

(defn mix        [a b t]               {:c/op :mix        :a a :b b :t t})
(defn lighten    [color amount]        {:c/op :lighten    :color color :amount amount})
(defn darken     [color amount]        {:c/op :darken     :color color :amount amount})
(defn saturate   [color amount]        {:c/op :saturate   :color color :amount amount})
(defn desaturate [color amount]        {:c/op :desaturate :color color :amount amount})
(defn alpha      [color opacity base]  {:c/op :alpha      :color color :opacity opacity :base base})
(defn str-cat [& args]         {:c/op :str        :args args})
(defn mix        [a b t]               {:c/op :mix        :a a :b b :t t})

;; ── Resolution engine ──────────────────────────────────────────────────────────

(defn- resolve-value
  "Resolve v to a hex string given ctx (map of keyword → hex string).
  Keyword refs are chased through ctx. {:c/op ...} nodes are evaluated.
  Throws if a ref is not in ctx — callers use try/catch for ordering."
  [v ctx]
  (cond
    (string? v)
    v

    (keyword? v)
    (let [resolved (ctx v)]
      (if resolved
        resolved
        (throw (ex-info (str "unresolved ref: " v) {:key v}))))

    (vector? v)
    (mapv #(resolve-value % ctx) v)

    (list? v)
    (let [[op & args] v
          ;; Map symbols to operation keys. Supports both bare and tc/ namespaced symbols.
          op-map {'mix :mix 'tc/mix :mix
                  'lighten :lighten 'tc/lighten :lighten
                  'darken :darken 'tc/darken :darken
                  'saturate :saturate 'tc/saturate :saturate
                  'desaturate :desaturate 'tc/desaturate :desaturate
                  'alpha :alpha 'tc/alpha :alpha
                  'rotate-hue :rotate-hue 'tc/rotate-hue :rotate-hue
                  'str-cat :str 'tc/str-cat :str}]
      (if-let [op-key (op-map op)]
        (resolve-value (assoc (zipmap [:a :b :t] args) ;; Placeholder for specific arg names
                              :c/op op-key
                              ;; Handle operations with different arg structures
                              :color (first args)
                              :amount (second args)
                              :args args
                              :opacity (second args)
                              :base (nth args 2 nil)
                              :degrees (second args))
                       ctx)
        (throw (ex-info (str "unknown op: " op) {:value v}))))

    (and (map? v) (contains? v :c/op))
    (let [r #(resolve-value % ctx)]
      (case (:c/op v)
        :str        (apply str (map r (:args v)))
        :mix        (mix-hex        (r (:a v))     (r (:b v)) (:t v))
        :lighten    (lighten-hex    (r (:color v)) (:amount v))
        :darken     (darken-hex     (r (:color v)) (:amount v))
        :saturate   (saturate-hex   (r (:color v)) (:amount v))
        :desaturate (desaturate-hex (r (:color v)) (:amount v))
        :alpha      (alpha-hex      (r (:color v)) (:opacity v) (r (:base v)))
        :rotate-hue (rotate-hue-hex (r (:color v)) (:degrees v))
        (throw (ex-info (str "unknown color op: " (:c/op v)) {:op v}))))

    :else v))

(defn- resolve-pass
  "One pass over pending. Entries whose deps are already in ctx get resolved.
  Returns [still-pending updated-ctx]."
  [pending ctx]
  (reduce (fn [[still-pending ctx] [k v]]
            (if-let [hex (try (resolve-value v ctx)
                              (catch clojure.lang.ExceptionInfo _ nil))]
              [still-pending (assoc ctx k hex)]
              [(assoc still-pending k v) ctx]))
          [{} ctx]
          pending))

(defn- resolve-all
  "Iteratively resolve entries in pending against ctx until empty.
  Throws on cycle or missing palette key."
  [pending ctx]
  (loop [pending pending ctx ctx]
    (if (empty? pending)
      ctx
      (let [[still-pending new-ctx] (resolve-pass pending ctx)]
        (if (= (count still-pending) (count pending))
          (throw (ex-info "unresolvable color refs — cycle or missing key"
                          {:unresolved (into {} still-pending)}))
          (recur still-pending new-ctx))))))

(defn resolve-theme
  "Merges schema defaults, application color maps, and a theme map into a single flat map,
  then resolves all references and color expressions.
  Returns a single resolved map containing hex strings for all keys.
  The input theme can have a :meta key which is ignored during resolution."
  [schema-defaults app-color-maps theme]
  (let [theme-data (dissoc theme :meta)
        ;; Precedence: defaults < app-color-maps < theme
        merged     (merge schema-defaults
                          app-color-maps
                          theme-data)]
    (resolve-all merged {})))

(defn resolver
  "Returns a lookup function for the completely resolved theme map."
  [resolved-theme]
  (fn
    ([role]
     (or (resolved-theme role)
         (throw (ex-info (str "unknown color role: " role)
                         {:role role :available (keys resolved-theme)}))))
    ([role default]
     (resolved-theme role default))))
