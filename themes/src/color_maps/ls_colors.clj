(ns color-maps.ls-colors)

(def color-map
  ;; All values are hex strings. The generator adds ANSI attribute codes
  ;; (bold, underline) for structural file-type semantics.
  {;; ── Special file types ────────────────────────────────────────────────
   :ls-colors/ls-dir       :syntax/keyword    ; directories              (bold in generator)
   :ls-colors/ls-file      :ui/fg             ; regular files
   :ls-colors/ls-exec      :ui/success        ; executables              (bold in generator)
   :ls-colors/ls-link      :syntax/method     ; symbolic links           (underline in generator)
   :ls-colors/ls-pipe      :orange            ; named pipes / FIFOs
   :ls-colors/ls-socket    :magenta           ; sockets
   :ls-colors/ls-block-dev :orange            ; block devices
   :ls-colors/ls-char-dev  :yellow            ; character devices
   :ls-colors/ls-missing   :ui/error          ; missing symlink targets
   :ls-colors/ls-orphan    :ui/error          ; orphaned symlinks

   ;; ── Text files (human-readable) ───────────────────────────────────────
   :ls-colors/ls-text      :syntax/string     ; plain text: .txt .md .org .rst etc.
   :ls-colors/ls-markup    :syntax/type       ; markup/data: .html .xml .svg
   :ls-colors/ls-data      :syntax/number     ; structured data: .json .yaml .toml .csv
   :ls-colors/ls-source    :syntax/keyword    ; source code: .py .js .rs .go .clj etc.
   :ls-colors/ls-config    :syntax/constant   ; config files: .conf .ini .env

   ;; ── Binary files ──────────────────────────────────────────────────────
   :ls-colors/ls-archive   :syntax/type       ; archives: .tar .gz .zip .7z etc. (bold)
   :ls-colors/ls-image     :magenta           ; images: .png .jpg .gif .webp etc.
   :ls-colors/ls-audio     :syntax/function   ; audio: .mp3 .flac .ogg .wav etc.
   :ls-colors/ls-video     :cyan              ; video: .mp4 .mkv .avi etc.
   :ls-colors/ls-document  :syntax/builtin    ; binary docs: .pdf .doc .xls .epub
   :ls-colors/ls-temp      :syntax/comment})  ; temp/backup: .bak .tmp .log *~ etc.

