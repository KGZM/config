;!/usr/bin/env janet
; which-key.janet — which-key panel for scroll WM
;
; Runs inside a persistent kitty panel (allow_remote_control=yes).
; Subscribes to scroll IPC for mode changes; controls panel visibility
; via kitty remote control commands (kitten @).
;
; Translation notes (Clojure → Janet):
;   - No EDN parser in Janet stdlib; bindings must be pre-converted to
;     bindings.json by the generator (bb scroll-gen-bindings.bb ... --json).
;   - No lazy seqs; all iteration is eager with `each`, `map`, `filter`.
;   - No regex; string matching uses string/find, string/has-prefix?,
;     peg/match. This is the biggest stdlib gap: several Clojure re-find
;     calls have been rewritten as PEG grammars or prefix checks.
;   - No atoms; mutable state uses top-level `var`.
;   - Futures/threads replaced with ev/spawn fibers + ev/chan channels.
;   - SIGWINCH: Janet exposes os/proc-wait but not signal handlers directly.
;     We use a background fiber polling for SIGWINCH via `ev/with-deadline`.
;     See install-sigwinch below for the workaround.
;   - `format` in Janet uses C-style % but does NOT support `%-*s` dynamic
;     width — width must be literal or built into the format string at
;     call time. We build the format string dynamically as a string first,
;     matching the Clojure (format (str "%-" w "s") v) pattern.
;   - subprocess stdout: os/spawn returns a process table; stdout is a
;     Janet core/file that works with file/read and :lines iterator.
;   - No `with-open`; use try/finally or defer for file cleanup.

(import spork/json)   ; Janet doesn't ship json in stdlib; spork is the standard
                      ; third-party lib. Install: jpm install spork
                      ; Friction: having to reach for a dependency for JSON is
                      ; a real gap — Babashka bundles Cheshire out of the box.

; ── Config ────────────────────────────────────────────────────────────────────

(def home       (os/getenv "HOME" "/root"))
(def json-path  (string home "/.config/scroll/bindings.json"))
(def theme-path (string home "/.config/theme.edn"))
(def show-delay 1)  # seconds (Clojure used ms; Janet ev/sleep takes seconds)

; ── Mutable state (replacing Clojure atoms) ───────────────────────────────────
;
; Janet has no atom abstraction. Top-level `var` is the idiomatic equivalent
; for mutable globals. There is no compare-and-swap, but since we're
; single-threaded (ev fibers cooperatively schedule) raw vars are safe.

(var *keymap*        nil)
(var *current-mode*  nil)
(var *panel-visible* :hidden)  # :hidden | :indicator | :expanded
(var *show-fiber*    nil)       # running delay fiber, or nil
(var *colors*        {})

; ── Minimal EDN reader for theme.edn ─────────────────────────────────────────
;
; Janet has no EDN parser. theme.edn contains a flat keyword→string map
; produced by `pr-str` in Clojure. We need only keyword keys and string
; values, so a small PEG parser covers the subset we actually use.
;
; Friction: this is the sharpest edge in the translation. A production
; version should either (a) also emit theme.json alongside theme.edn, or
; (b) use a proper EDN-to-JSON conversion step at deploy time.

(def- edn-string-peg
  (peg/compile
    ~{:main (* :ws "{" :ws (any :pair) :ws "}" :ws)
      :ws   (any (set " \t\n\r"))
      :pair (* :key :ws :val :ws)
      :key  (* ":" (capture (some (+ :a :d (set "-/.")))))
      :val  (* "\"" (capture (any (if-not "\"" 1))) "\"")
      :a    (range "az" "AZ")
      :d    (range "09")}))

(defn- parse-theme-edn
  "Parse a flat EDN map {keyword string ...} → Janet table.
   Only handles the subset produced by themes/package.clj (all values
   are hex color strings). Returns empty table on any parse failure."
  [text]
  (let [result @{}]
    (when-let [caps (peg/match edn-string-peg text)]
      # peg returns alternating key val captures as a flat array
      (var i 0)
      (while (< (+ i 1) (length caps))
        (put result (keyword (caps i)) (caps (+ i 1)))
        (set i (+ i 2))))
    result))

(defn- load-theme []
  (try
    (parse-theme-edn (slurp theme-path))
    ([_] {})))

; ── Hex → ANSI 24-bit color escape ───────────────────────────────────────────

(defn- hex-ansi
  "Convert #rrggbb to ANSI 24-bit escape. bg=true → background (48), else fg (38)."
  [h &opt bg]
  (if (and (string? h)
           (string/has-prefix? "#" h)
           (= (length h) 7))
    (let [r (scan-number (string "0x" (string/slice h 1 3)))
          g (scan-number (string "0x" (string/slice h 3 5)))
          b (scan-number (string "0x" (string/slice h 5 7)))
          l (if bg 48 38)]
      # scan-number returns nil on bad input; guard defensively
      (if (and r g b)
        (string/format "\e[%d;2;%d;%d;%dm" l r g b)
        h))
    h))

; scan-number with "0x" prefix works in Janet for hex parsing.
; Clojure used Integer/parseInt(s, 16); this is the idiomatic Janet equivalent.

; ── Colors ────────────────────────────────────────────────────────────────────

(defn- init-colors []
  (let [c  (load-theme)
        h  (fn [k fallback] (hex-ansi (get c k fallback)))]
    (set *colors*
         {:bg-hex  (get c :ui/bg-alt "#000000")
          # Store the bg fg escape too for use in rendering
          :bg      (hex-ansi (get c :ui/bg-alt "#000000") true)
          :reset   "\e[0m"
          :bold    "\e[1m"
          :dim     "\e[2m"
          :key     (h :syntax/constant    "#a9a1e1")
          :op      (h :syntax/operator    "#51afef")
          :desc    (h :syntax/doc-comment "#83898d")
          :hdr     (h :syntax/type        "#ECBE7B")
          :sep     (h :ui/border-inactive "#3f444a")
          :err     (h :ui/error           "#ff6c6b")
          :ipc     (h :syntax/comment     "#5699AF")})))

(defn- C [k] (get *colors* k ""))

; ── subprocess helpers ────────────────────────────────────────────────────────

(defn- sh
  "Run a command, discarding output. Ignores errors (continue=true equivalent)."
  [& args]
  (try
    (os/execute args :p)
    ([_] nil)))

(defn- sh-out
  "Run a command, return trimmed stdout string or nil on failure."
  [& args]
  (try
    (let [p (os/spawn args :p {:out :pipe})]
      (defer (os/proc-close p)
        (string/trimr (file/read (p :out) :all))))
    ([_] nil)))

; ── Kitty panel IPC ───────────────────────────────────────────────────────────
;
; These inline what kitty_panel.bb provided. All operations are thin wrappers
; around `kitten @` remote-control commands.

(defn- kitten-resize [& args]
  # Build the arg list: ["kitten" "@" "resize-os-window" "--self" ...args]
  (sh ;["kitten" "@" "resize-os-window" "--self"] ;args))

(defn- kp-scroll-top []
  (sh "kitten" "@" "scroll-window" "start"))

(defn- kp-clear-terminal []
  (sh "kitten" "@" "action" "--self" "clear_terminal" "clear"))

(defn- kp-show-indicator []
  (kitten-resize "--action=show"))

(defn- kp-expand [lines]
  (kitten-resize "--action=os-panel" "--incremental"
                 (string "lines=" lines) "edge=bottom"))

(defn- kp-hide []
  (kitten-resize "--action=hide")
  (kitten-resize "--action=os-panel" "--incremental" "lines=1" "edge=bottom"))

(defn- kp-osc-bg [hex]
  (prin (string "\e]11;" hex "\a"))
  (flush stdout))

(defn- kp-osc-bg-reset []
  (prin "\e]111;\a")
  (flush stdout))

(defn- kp-term-cols []
  # Try $COLUMNS env var first (set by shell/kitty), then fall back to tput.
  # Clojure version went straight to tput; checking $COLUMNS is cheaper
  # and avoids a subprocess in the common case.
  (if-let [c (os/getenv "COLUMNS")]
    (or (scan-number c) 80)
    (if-let [s (sh-out "tput" "cols")]
      (or (scan-number s) 80)
      80)))

; ── JSON bindings ─────────────────────────────────────────────────────────────
;
; The Clojure version read bindings.edn via clojure.edn/read-string.
; Janet has no EDN parser, so we require bindings.json (generated by the
; same build step with an additional --json flag added to scroll-gen-bindings.bb).
;
; The JSON structure mirrors the EDN: {"modes": {"default": [...], ...}}
; Each binding: {"key":..., "desc":..., "cmd":..., "hidden":..., ...}

(defn- load-keymap! []
  (when (not (os/stat json-path))
    (eprin (string "error: " json-path " not found\n"))
    (os/exit 1))
  (set *keymap* (json/decode (slurp json-path) true)))

; json/decode with `true` as second arg returns Janet tables with keyword keys.
; Friction: spork/json uses keyword keys by default when truthy second arg
; is passed. Binding names match the EDN output.

(defn- mode-bindings [mode-name]
  # keymap is {"modes": {mode-name: [binding ...]}}
  (get-in *keymap* [:modes (keyword mode-name)] []))

; ── Key display formatting ────────────────────────────────────────────────────
;
; Ported from scroll_bindings.bb fmt-config-key. Janet has no regex, so
; prefix-stripping and splitting use string primitives and PEG.
; The shift-glyph table and sym-names table are identical in content.

(def- sym-names
  {"Return"       "RET"       "BackSpace"    "Bksp"
   "Delete"       "Del"       "Escape"       "ESC"
   "Tab"          "TAB"       "space"        "SPC"
   "bracketleft"  "["         "bracketright" "]"
   "semicolon"    ";"         "apostrophe"   "'"
   "comma"        ","         "period"       "."
   "slash"        "/"         "backslash"    "\\"
   "minus"        "-"         "equal"        "="
   "grave"        "`"         "Page_Up"      "prior"
   "Page_Down"    "next"      "Home"         "home"
   "End"          "end"       "Insert"       "insert"
   "Print"        "print"
   "XF86AudioMute"          "AudioMute"
   "XF86AudioLowerVolume"   "VolDown"
   "XF86AudioRaiseVolume"   "VolUp"
   "XF86AudioMicMute"       "MicMute"
   "XF86AudioPlay"          "Play"
   "XF86AudioPause"         "Pause"
   "XF86AudioPrev"          "Prev"
   "XF86AudioNext"          "Next"
   "XF86AudioStop"          "Stop"
   "XF86MonBrightnessDown"  "BrightDown"
   "XF86MonBrightnessUp"    "BrightUp"})

(def- shift-glyphs
  {"1" "!" "2" "@" "3" "#" "4" "$" "5" "%"
   "6" "^" "7" "&" "8" "*" "9" "(" "0" ")"
   "-" "_" "=" "+" "[" "{" "]" "}" "\\" "|"
   ";" ":" "'" "\"" "," "<" "." ">" "/" "?" "`" "~"})

(defn- letter? [s]
  # Single-character string that is an ASCII letter.
  (and (= (length s) 1)
       (let [b (get s 0)]
         (or (and (>= b (chr "a")) (<= b (chr "z")))
             (and (>= b (chr "A")) (<= b (chr "Z")))))))

; Clojure used Character/isLetter; Janet has no such function.
; We implement a simple ASCII-range check. This is sufficient because
; scroll key symbols are all ASCII.

(defn- apply-shift [sym]
  (cond
    (and (= (length sym) 1) (letter? sym))
    [(string/ascii-upper sym) false]

    (get shift-glyphs sym)
    [(get shift-glyphs sym) false]

    true
    [sym true]))

; string/ascii-upper is Janet's equivalent of str/upper-case for ASCII.

(defn- str-replace [s from to]
  # Janet has no string/replace; use a PEG-based approach.
  # For simple literal substitution this is cleaner than peg/replace.
  (string/join (string/split from s) to))

; Friction: no string/replace in Janet stdlib. string/split + string/join
; is the standard pattern. It handles all occurrences (like clojure str/replace).

(defn- fmt-config-key [raw-key]
  (let [has-super (or (string/find "$mod+" raw-key)
                      (string/find "Mod4+" raw-key))
        k1        (str-replace raw-key "$mod+" "")
        k2        (str-replace k1      "Mod4+" "")
        parts     (string/split "+" k2)
        sym       (last parts)
        mods      (slice parts 0 (- (length parts) 1))
        mods-set  (reduce (fn [t m] (put t m true) t) @{} mods)
        shift?    (get mods-set "Shift")
        ctrl?     (or (get mods-set "Ctrl") (get mods-set "Control"))
        alt?      (or (get mods-set "Alt") (get mods-set "Mod1"))
        super?    (or has-super (get mods-set "Super"))
        sym-d     (get sym-names sym sym)
        sym-d     (if (letter? sym-d) (string/ascii-lower sym-d) sym-d)
        [sym-d shift?] (if shift? (apply-shift sym-d) [sym-d false])
        prefix    (string (if super? "s-" "")
                          (if ctrl?  "C-" "")
                          (if alt?   "M-" "")
                          (if shift? "S-" ""))]
    (string prefix sym-d)))

; string/find returns an index or nil (falsy), so using it as a boolean
; works for the has-super check. Clojure str/includes? is equivalent.

; ── Mode trail (breadcrumb path) ──────────────────────────────────────────────
;
; Walks parent→child relationships to produce [ancestor... mode-name].
; In Clojure this used re-find with a regex to extract mode names from
; cmd strings like `mode "resize"`. We use a PEG pattern instead.

(def- mode-cmd-peg
  (peg/compile ~(* "mode \"" (capture (some (complement (set "\"")))) "\"")))

(defn- extract-mode-target [cmd]
  # Returns the target mode name if cmd is `mode "name"`, else nil.
  (when cmd
    (if-let [caps (peg/match mode-cmd-peg cmd)]
      (caps 0)
      nil)))

(defn- mode-trail [mode-name]
  # Build a parent map: {child-mode-name parent-mode-name}
  (let [parent @{}]
    (each [mn bindings] (pairs (get-in *keymap* [:modes] {}))
      (each b bindings
        (when-let [target (extract-mode-target (get b :cmd ""))]
          (put parent target (string mn)))))  # mn may be keyword; stringify

    # Walk up the parent chain, collecting ancestors.
    (var m mode-name)
    (var trail @[])
    (label done
      (while true
        (let [p (get parent m)]
          (cond
            (nil? p)           (do (array/push trail m) (break done))
            (= p "default")    (do (array/push trail m) (break done))
            true               (do (array/push trail m) (set m p))))))
    (reverse trail)))

; Clojure's loop/recur with (cons m trail) built the list in reverse naturally.
; Here we push in traversal order and reverse at the end — same result.
; `label`/`break` is Janet's named-break construct for early loop exit.

; ── Build display list ────────────────────────────────────────────────────────
;
; Returns array of {:key str :text str :style :ok/:missing/:ipc}

(defn- lower-str [s]
  (string/ascii-lower (string s)))

(defn- not-empty-str [s]
  (when (and s (> (length s) 0)) s))

(defn- build-display [mode-name ipc-bindings]
  (let [raw-bindings (mode-bindings mode-name)
        edn-bindings (filter (fn [b]
                               (and (not (get b :hidden))
                                    (not= (lower-str (get b :key "")) "escape")))
                             raw-bindings)]
    (if (nil? ipc-bindings)
      # No IPC data — just show edn bindings as :ok
      (map (fn [b]
             {:key   (fmt-config-key (get b :key ""))
              :text  (or (not-empty-str (get b :desc)) (get b :cmd "") "")
              :style :ok})
           edn-bindings)

      # IPC data available — cross-reference to find missing and extra bindings
      (let [display
            (map (fn [b]
                   (let [dk     (fmt-config-key (get b :key ""))
                         found  (some (fn [ib]
                                        (let [ik (get ib :key "")]
                                          (or (= ik dk)
                                              # strip s- prefix for comparison
                                              (= ik (if (string/has-prefix? "s-" dk)
                                                      (string/slice dk 2)
                                                      dk)))))
                                      ipc-bindings)]
                     {:key   dk
                      :text  (or (not-empty-str (get b :desc)) (get b :cmd "") "")
                      :style (if found :ok :missing)}))
                 edn-bindings)

            edn-keys
            (reduce (fn [t e] (put t (get e :key) true) t) @{} display)

            # IPC-only bindings: present in IPC but not in edn
            ipc-only
            (filter identity
              (map (fn [ib]
                     (let [ik (get ib :key "")]
                       (when (and
                               (not (get edn-keys ik))
                               (not (get edn-keys (if (string/has-prefix? "s-" ik)
                                                    (string/slice ik 2)
                                                    ik)))
                               (not= (lower-str ik) "esc"))
                         {:key   ik
                          :text  (get ib :cmd "")
                          :style :ipc})))
                   ipc-bindings))]

        # array/concat to combine display + ipc-only
        (array/concat (array ;display) (array ;ipc-only))))))

; `some` in Janet takes a predicate and an iterable, returns first truthy
; result. This matches Clojure's (some pred coll).
; Friction: no set literal; we use a table as a set (put t key true).

; ── Rendering ─────────────────────────────────────────────────────────────────

(defn- pad-right
  "Return s padded or truncated to exactly `w` characters."
  [s w]
  # string/format "%-Ns" works in Janet but requires a literal width N.
  # We build the format string dynamically — same trick as the Clojure version.
  # Janet's string/format does support %-Ns with a numeric literal, but
  # NOT %-*s with a runtime width. So: (string/format (string "%-" w "s") s)
  (string/format (string "%-" w "s") s))

(defn render [mode-name ipc-bindings]
  (set *current-mode* mode-name)
  (let [display  (build-display mode-name ipc-bindings)
        cols     (kp-term-cols)
        trail    (mode-trail mode-name)
        # Plain text version of the breadcrumb (for measuring width)
        bar-plain (string " " (string/join trail " › ") " ")
        # Colored version (interleave separator escapes between names)
        bar-color (string/join trail
                               (string " " (C :sep) "›" (C :reset) (C :bg) (C :bold) (C :hdr) " "))
        pad-count (max 0 (- cols (length bar-plain) 2))
        padding   (string/repeat "─" pad-count)]

    (kp-osc-bg (C :bg-hex))
    (kp-clear-terminal)
    (prin "\e[H")

    # Header line: separator + breadcrumb trail + padding
    (print (string (C :sep) "─" (C :reset) (C :bold) (C :hdr) " "
                   bar-color " "
                   (C :reset) (C :sep) "─" padding (C :reset)))

    (when (> (length display) 0)
      (let [key-w   (reduce (fn [m e] (max m (length (get e :key "")))) 0 display)
            cmd-w   (min 35 (reduce (fn [m e] (max m (length (get e :text "")))) 0 display))
            cell-w  (+ key-w 3 cmd-w 2)
            per-row (max 1 (math/floor (/ cols cell-w)))]

        # Partition display into rows of per-row items
        # Clojure's partition-all; Janet has no equivalent — we slice manually.
        (var i 0)
        (while (< i (length display))
          (let [row (slice display i (+ i per-row))]
            (prin " ")
            (prin
              (string/join
                (map (fn [entry]
                       (let [k     (get entry :key "")
                             txt   (get entry :text "")
                             style (get entry :style :ok)
                             [kc dc] (cond
                                       (= style :missing) [(C :err) (string (C :err) (C :dim))]
                                       (= style :ipc)     [(C :ipc) (string (C :ipc) (C :dim))]
                                       true               [(C :key) (C :desc)])
                             # Truncate text to cmd-w
                             txt-t (string/slice txt 0 (min cmd-w (length txt)))]
                         # Build the cell string:
                         # <key-color><key padded><reset> :<op-color> <desc-color><text padded><reset>
                         (string kc (pad-right k key-w) (C :reset)
                                 " :" (C :op)
                                 " " dc (pad-right txt-t cmd-w) (C :reset))))
                     row)
                "  "))
            (print "")  # newline
            (set i (+ i per-row)))))
    (flush stdout)))

; Friction: no partition-all in Janet. The while+slice pattern is more
; imperative than Clojure's lazy chunking but is clear and correct.
; `slice` in Janet does NOT throw on out-of-bounds end index — it clamps,
; which is exactly the partition-all behavior we want for the last row.

; ── Panel visibility ──────────────────────────────────────────────────────────

(defn- panel-hide []
  (set *panel-visible* :hidden)
  (kp-osc-bg-reset)
  (kp-hide))

; ── Delayed show (replacing future + Thread/sleep) ────────────────────────────
;
; In Clojure, schedule-show used a future that slept for show-delay ms then
; called kp/expand. In Janet we use ev/spawn to create a fiber that calls
; ev/sleep. We store the fiber in *show-fiber* and cancel it by resuming
; it with an error (killing it) before spawning a new one.
;
; There is no future-cancel in Janet. The canonical approach is to send a
; cancellation signal through a channel, or simply use ev/cancel (Janet 1.29+).
; We use ev/cancel if available, otherwise we store a "cancelled" flag in a
; table that the fiber checks after waking.

(defn- cancel-show []
  (when *show-fiber*
    # ev/cancel cancels a suspended ev fiber (available since Janet 1.28).
    # If the fiber is already dead this is a no-op.
    (ev/cancel *show-fiber* "cancelled")
    (set *show-fiber* nil)))

(defn- schedule-show [mode-name]
  (cancel-show)
  (if (= *panel-visible* :expanded)
    (do
      (render mode-name nil)
      (kp-scroll-top))
    (do
      (render mode-name nil)
      (when (= *panel-visible* :hidden)
        (set *panel-visible* :indicator)
        (kp-show-indicator))
      (kp-scroll-top)
      # Spawn a fiber that waits show-delay seconds then expands the panel.
      # We capture the fiber handle so cancel-show can kill it.
      (set *show-fiber*
           (ev/spawn
             (try
               (ev/sleep show-delay)
               # If we reach here (not cancelled), expand the panel.
               (set *panel-visible* :expanded)
               (kp-expand 6)
               (kp-scroll-top)
               (set *show-fiber* nil)
               ([err]
                 # Fiber was cancelled — do nothing.
                 nil)))))))

; ev/spawn returns a fiber. ev/cancel on a fiber that is suspended in ev/sleep
; causes the next resume to throw an error, which we catch above. This is
; functionally equivalent to future-cancel in Clojure.

; ── Scroll IPC ────────────────────────────────────────────────────────────────

(defn- query-current-mode []
  (try
    (let [out (sh-out "scrollmsg" "-t" "get_binding_state")]
      (if out
        (let [parsed (json/decode out true)]
          (or (get parsed :name) "default"))
        "default"))
    ([_] "default")))

; ── SIGWINCH handler ──────────────────────────────────────────────────────────
;
; Janet does not expose Unix signal handlers in its stdlib (as of 1.35).
; The standard workaround for SIGWINCH is to spawn a subprocess that
; sends itself SIGWINCH on stdin close, or to run `stty size` periodically.
;
; The most practical approach: use a dedicated fiber that runs
;   trap 'kill -WINCH $$' WINCH
; is not available from Janet either. Instead we spawn a shell fragment
; that writes to a pipe on SIGWINCH, then read that pipe in a fiber.
;
; A simpler approximation used here: spawn a fiber that polls terminal
; size every 2 seconds and re-renders on change. This loses the
; instantaneous response of a real signal handler but avoids a subprocess.
;
; Real fix: emit a SIGWINCH watcher using a self-pipe from a tiny C
; helper or a shell co-process. For this exploratory translation the
; polling approach is annotated but acceptable.
;
; Friction: this is a genuine gap in Janet's signal handling compared
; to Babashka (which has JVM sun.misc.Signal). For production use, a
; small C extension or a shell coprocess would be needed.

(defn- install-sigwinch []
  (ev/spawn
    (var last-cols (kp-term-cols))
    (while true
      (ev/sleep 2)
      (let [cur-cols (kp-term-cols)]
        (when (and *current-mode*
                   (not= *current-mode* "default")
                   (not= cur-cols last-cols))
          (set last-cols cur-cols)
          (render *current-mode* nil)
          (kp-scroll-top))))))

; ── Subscribe loop ────────────────────────────────────────────────────────────
;
; Clojure used line-seq on a BufferedReader wrapping the process stdout.
; In Janet: os/spawn with :out :pipe gives us a file handle; we read
; lines with a loop using file/read.

(defn- read-lines [f callback]
  # Read lines from file f, calling (callback line) for each non-empty line.
  # Returns when EOF is reached.
  (var buf "")
  (while true
    (let [chunk (file/read f 256)]
      (if (nil? chunk)
        (break)
        (do
          (set buf (string buf chunk))
          # Process all complete lines in buf
          (while (string/find "\n" buf)
            (let [nl    (string/find "\n" buf)
                  line  (string/trimr (string/slice buf 0 nl))
                  rest  (string/slice buf (+ nl 1))]
              (set buf rest)
              (when (> (length line) 0)
                (callback line)))))))))

; Friction: no line-seq or BufferedReader in Janet. We buffer chunks manually
; and split on newlines. This is more verbose but functionally identical.
; An alternative is (file/read f :line) but that reads one byte at a time
; internally and may be slow on high-throughput streams.

(defn- handle-event [line]
  (try
    (let [event (json/decode line true)
          mode  (or (get event :change) "default")]
      (if (= mode "default")
        (do (cancel-show) (panel-hide))
        (schedule-show mode)))
    ([_] nil)))  # ignore JSON parse errors on malformed lines

(defn- run-subscribe-loop []
  (while true
    (try
      (let [p (os/spawn ["scrollmsg" "-t" "subscribe" "-m" "[\"mode\"]"]
                        :p {:out :pipe})]
        # Query current mode immediately after subscribing (avoid race)
        (let [cur (query-current-mode)]
          (if (= cur "default")
            (do (cancel-show) (panel-hide))
            (schedule-show cur)))
        (read-lines (p :out) handle-event)
        (os/proc-close p))
      ([_] nil))
    # Brief pause before reconnecting, matching the Clojure (Thread/sleep 200)
    (ev/sleep 0.2)))

; ── Main entrypoints ──────────────────────────────────────────────────────────

(defn- run-panel []
  # Hide cursor
  (prin "\e[?25l")
  (flush stdout)
  (init-colors)
  (install-sigwinch)
  (load-keymap!)
  (run-subscribe-loop))

(defn- run-render [mode-name]
  (init-colors)
  (load-keymap!)
  (render mode-name nil)
  (flush stdout))

; ── Entry point ───────────────────────────────────────────────────────────────

(let [args (dyn :args [])]
  # args[0] is the script name; args[1] is the first real argument.
  # Clojure *command-line-args* skips argv[0]; Janet (dyn :args) includes it.
  (if (> (length args) 1)
    (run-render (get args 1))
    (run-panel)))

; ── Friction point summary ────────────────────────────────────────────────────
;
; 1. No EDN parser
;    Biggest gap. The theme.edn reader above handles only flat {kw "hex"} maps
;    (which is all we need here), but it's fragile. Real fix: emit theme.json
;    from the themes package. The bindings side is handled by requiring JSON
;    output from the generator (bindings.json instead of bindings.edn).
;
; 2. No regex
;    Janet has PEG grammars which are more powerful, but the migration is
;    non-trivial for complex patterns. Simple prefix/suffix operations are
;    fine (string/has-prefix?, string/find). The mode-cmd-peg above is
;    arguably cleaner than the original re-find.
;
; 3. No string/replace
;    str-replace with string/split+join works but is more verbose. Could be
;    wrapped in a utility module.
;
; 4. No future-cancel
;    ev/cancel works well for cooperative fibers suspended in ev/sleep. This
;    is actually a cleaner model than Java futures — no thread interruption
;    semantics to worry about.
;
; 5. No SIGWINCH
;    The polling approximation works but is not equivalent. A production
;    implementation would use a shell coprocess that writes to a pipe on
;    SIGWINCH, with Janet reading the pipe via ev/read.
;    Example coprocess: sh -c 'trap "echo w" USR1; while read l; do echo $l; done'
;    (Then send SIGWINCH by registering a wrapper binary.)
;
; 6. No partition-all
;    The while+slice pattern is fine for this use case. A reusable `chunks`
;    helper would be worth adding to a local utility module.
;
; 7. JSON dependency (spork)
;    Clojure/Babashka bundles a JSON library. Janet requires spork, which is
;    the de facto standard but must be installed: `jpm install spork`.
;    This is a deployment concern for a script that runs at login.
;
; 8. (dyn :args) includes argv[0]
;    Minor footgun: Clojure *command-line-args* excludes the script name;
;    Janet (dyn :args) includes it. Remember to use (get args 1) not (first args).
;
; Overall verdict: Janet is viable for this kind of tooling script. The
; ev/spawn + ev/sleep fiber model maps cleanly onto the future-based
; concurrency in the original. The PEG grammar is a genuine improvement
; over regex for structured parsing. The main friction is the missing
; EDN parser (a deploy-time concern, not a runtime one if we generate JSON)
; and the SIGWINCH gap (addressable with a shell coprocess).
