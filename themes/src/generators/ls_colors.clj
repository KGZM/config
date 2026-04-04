(ns generators.ls-colors
  (:require [clojure.string :as str]))

;; ── ANSI helpers ──────────────────────────────────────────────────────────────

(defn- hex->rgb [hex]
  (let [h (str/replace hex "#" "")]
    [(Integer/parseInt (subs h 0 2) 16)
     (Integer/parseInt (subs h 2 4) 16)
     (Integer/parseInt (subs h 4 6) 16)]))

(defn- fg [hex]
  (let [[r g b] (hex->rgb hex)]
    (str "38;2;" r ";" g ";" b)))

(defn- bold  [code] (str "1;"  code))
(defn- under [code] (str "4;"  code))

;; ── Extension lists (text vs binary) ─────────────────────────────────────────

(def ^:private text-exts
  ["*.txt" "*.text" "*.md" "*.markdown" "*.org" "*.rst" "*.adoc" "*.textile"
   "*.wiki" "*.pod" "*.man"])

(def ^:private markup-exts
  ["*.html" "*.htm" "*.xhtml" "*.xml" "*.xsl" "*.xslt" "*.svg"
   "*.tex" "*.latex" "*.sty"])

(def ^:private data-exts
  ["*.json" "*.jsonc" "*.json5" "*.yaml" "*.yml" "*.toml" "*.csv" "*.tsv"
   "*.ini" "*.nix" "*.dhall" "*.plist" "*.hcl" "*.tf"])

(def ^:private source-exts
  ;; Lisps
  ["*.clj" "*.cljs" "*.cljc" "*.edn" "*.el" "*.lisp" "*.scm" "*.rkt"
   ;; Shells
   "*.fish" "*.sh" "*.bash" "*.zsh" "*.ksh" "*.csh"
   ;; Scripting
   "*.py" "*.rb" "*.pl" "*.pm" "*.lua" "*.r" "*.R" "*.jl"
   ;; Web
   "*.js" "*.mjs" "*.cjs" "*.ts" "*.jsx" "*.tsx"
   "*.css" "*.scss" "*.sass" "*.less"
   ;; Systems
   "*.rs" "*.go" "*.c" "*.cpp" "*.cc" "*.cxx" "*.h" "*.hpp" "*.hxx"
   "*.java" "*.kt" "*.kts" "*.swift" "*.cs" "*.fs" "*.fsx"
   ;; Functional
   "*.hs" "*.lhs" "*.ml" "*.mli" "*.ex" "*.exs" "*.erl" "*.hrl"
   ;; Markup-ish / templates
   "*.bb" "*.clj" "*.jinja" "*.j2" "*.tmpl" "*.tpl"
   ;; Config-as-code
   "*.vim" "*.vimrc" "*Makefile" "*.mk" "*.cmake"])

(def ^:private config-exts
  ["*.conf" "*.cfg" "*.config" "*.env" "*.envrc"
   "*.properties" "*.profile" "*.rc" "*.rules"])

(def ^:private archive-exts
  ["*.tar" "*.gz" "*.tgz" "*.bz2" "*.tbz2" "*.xz" "*.txz"
   "*.zst" "*.tzst" "*.lz4" "*.lzma" "*.br"
   "*.zip" "*.7z" "*.rar" "*.jar" "*.war" "*.ear"
   "*.deb" "*.rpm" "*.pkg" "*.apk" "*.snap" "*.flatpak"
   "*.iso" "*.img" "*.dmg"])

(def ^:private image-exts
  ["*.png" "*.jpg" "*.jpeg" "*.gif" "*.webp" "*.avif" "*.heic" "*.heif"
   "*.ico" "*.bmp" "*.tiff" "*.tif" "*.raw" "*.cr2" "*.nef" "*.arw"
   "*.xcf" "*.psd" "*.ai" "*.eps"])

(def ^:private audio-exts
  ["*.mp3" "*.flac" "*.ogg" "*.oga" "*.opus" "*.wav" "*.aac"
   "*.m4a" "*.wma" "*.mka" "*.mid" "*.midi" "*.ape" "*.wv"])

(def ^:private video-exts
  ["*.mp4" "*.m4v" "*.mkv" "*.avi" "*.mov" "*.wmv" "*.flv"
   "*.webm" "*.ogv" "*.mpg" "*.mpeg" "*.ts" "*.m2ts" "*.vob"])

(def ^:private document-exts
  ["*.pdf" "*.doc" "*.docx" "*.xls" "*.xlsx" "*.ppt" "*.pptx"
   "*.odt" "*.ods" "*.odp" "*.odg" "*.epub" "*.djvu" "*.mobi"
   "*.rtf" "*.ps"])

(def ^:private temp-exts
  ["*.bak" "*.tmp" "*.temp" "*.swp" "*.swo" "*.swn"
   "*.orig" "*.old" "*.rej" "*~" "*.log" "*.pid" "*.lock"])

;; ── Assembly ──────────────────────────────────────────────────────────────────

(defn- ext-entries [exts code]
  (str/join ":" (map #(str % "=" code) exts)))

(defn generate [theme-name cm]
  (let [ls-val (str/join ":"
                 ["rs=0"
                  (str "di=" (bold  (fg (cm :ls-colors/ls-dir))))
                  (str "fi=" (fg (cm :ls-colors/ls-file)))
                  (str "ln=" (under (fg (cm :ls-colors/ls-link))))
                  (str "pi=" (fg (cm :ls-colors/ls-pipe)))
                  (str "so=" (fg (cm :ls-colors/ls-socket)))
                  (str "bd=" (fg (cm :ls-colors/ls-block-dev)))
                  (str "cd=" (fg (cm :ls-colors/ls-char-dev)))
                  (str "mi=" (fg (cm :ls-colors/ls-missing)))
                  (str "or=" (fg (cm :ls-colors/ls-orphan)))
                  (str "ex=" (bold (fg (cm :ls-colors/ls-exec))))
                  (ext-entries text-exts     (fg (cm :ls-colors/ls-text)))
                  (ext-entries markup-exts   (fg (cm :ls-colors/ls-markup)))
                  (ext-entries data-exts     (fg (cm :ls-colors/ls-data)))
                  (ext-entries source-exts   (fg (cm :ls-colors/ls-source)))
                  (ext-entries config-exts   (fg (cm :ls-colors/ls-config)))
                  (ext-entries archive-exts  (bold (fg (cm :ls-colors/ls-archive))))
                  (ext-entries image-exts    (fg (cm :ls-colors/ls-image)))
                  (ext-entries audio-exts    (fg (cm :ls-colors/ls-audio)))
                  (ext-entries video-exts    (fg (cm :ls-colors/ls-video)))
                  (ext-entries document-exts (fg (cm :ls-colors/ls-document)))
                  (ext-entries temp-exts     (fg (cm :ls-colors/ls-temp)))])]
    (str "# Generated from " theme-name " — do not edit\n"
         "set -gx LS_COLORS '" ls-val "'\n")))
