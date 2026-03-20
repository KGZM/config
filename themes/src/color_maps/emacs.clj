(ns color-maps.emacs)

(def color-map
  {;; ── Doom color variable definitions ────────────────────────────────────────
   :emacs/bg         :ui/bg
   :emacs/bg-alt     :ui/bg-alt
   :emacs/base0      :base0
   :emacs/base1      :base1
   :emacs/base2      :base2
   :emacs/base3      :base3
   :emacs/base4      :base4
   :emacs/base5      :base5
   :emacs/base6      :base6
   :emacs/base7      :base7
   :emacs/base8      :base8
   :emacs/fg-alt     :ui/fg-alt
   :emacs/fg         :ui/fg
   :emacs/grey       :grey
   :emacs/red        :red
   :emacs/orange     :orange
   :emacs/green      :green
   :emacs/teal       :teal
   :emacs/yellow     :yellow
   :emacs/blue       :blue
   :emacs/dark-blue  :dark-blue
   :emacs/magenta    :magenta
   :emacs/violet     :violet
   :emacs/cyan       :cyan
   :emacs/dark-cyan  :dark-cyan
   :emacs/highlight    :ui/highlight
   :emacs/vertical-bar :ui/bg-alt
   :emacs/selection    :ui/selection-bg
   :emacs/builtin      :syntax/builtin
   :emacs/comments     :syntax/comment
   :emacs/doc-comments :syntax/doc-comment
   :emacs/constants    :syntax/constant
   :emacs/functions    :syntax/function
   :emacs/keywords     :syntax/keyword
   :emacs/methods      :syntax/method
   :emacs/operators    :syntax/operator
   :emacs/type         :syntax/type
   :emacs/strings      :syntax/string
   :emacs/variables    :syntax/variable
   :emacs/numbers      :syntax/number
   :emacs/region       :ui/region
   :emacs/error        :ui/error
   :emacs/warning      :ui/warning
   :emacs/success      :ui/success
   :emacs/vc-modified  :ui/vc-modified
   :emacs/vc-added     :ui/vc-added
   :emacs/vc-deleted   :ui/vc-deleted
   :emacs/modeline-fg          :ui/modeline-fg
   :emacs/modeline-bg          :ui/modeline-bg
   :emacs/modeline-fg-alt      :ui/modeline-fg-alt
   :emacs/modeline-bg-inactive :ui/modeline-bg-inactive

   ;; ── Terminal colors ───────────────────────────────────────────────────
   :terminal/black             :ui/bg
   :terminal/red               :red
   :terminal/green             :green
   :terminal/yellow            :yellow
   :terminal/blue              :blue
   :terminal/magenta           :magenta
   :terminal/cyan              :cyan
   :terminal/white             :ui/fg
   :terminal/bright-black      :grey
   :terminal/bright-red        :red
   :terminal/bright-green      :green
   :terminal/bright-yellow     :yellow
   :terminal/bright-blue       :blue
   :terminal/bright-magenta    :violet
   :terminal/bright-cyan       :teal
   :terminal/bright-white      :base8

   ;; ── Face override color slots ───────────────────────────────────────────
   ;; Convention: :emacs.face.<face-name>/<property>
   ;; The generator groups these by face name and merges with face-styles.

   ;; Mode line — pin distant-foreground so Emacs never substitutes a dark bg.
   ;; The base sets mode-line-emphasis :foreground to `highlight` (a bg shade);
   ;; mapping it to :fg keeps segment text readable on a dark modeline.
   :emacs.face.mode-line/background              :ui/modeline-bg
   :emacs.face.mode-line/foreground              :ui/modeline-fg
   :emacs.face.mode-line/distant-foreground      :ui/modeline-fg
   :emacs.face.mode-line-inactive/background              :ui/modeline-bg-inactive
   :emacs.face.mode-line-inactive/foreground              :ui/modeline-fg-alt
   :emacs.face.mode-line-inactive/distant-foreground      :ui/modeline-fg-alt
   :emacs.face.mode-line-emphasis/foreground              :ui/fg
   :emacs.face.mode-line-emphasis/distant-foreground      :ui/fg

   ;; doom-modeline
   :emacs.face.doom-modeline-bar/background               :ui/modeline-bg
   :emacs.face.doom-modeline-buffer-modified/foreground   :ui/vc-modified
   :emacs.face.doom-modeline-info/foreground              :ui/success
   :emacs.face.doom-modeline-warning/foreground           :ui/warning
   :emacs.face.doom-modeline-urgent/foreground            :ui/error
   :emacs.face.doom-modeline-lsp-success/foreground       :ui/success
   :emacs.face.doom-modeline-evil-normal-state/foreground   :green
   :emacs.face.doom-modeline-evil-insert-state/foreground   :blue
   :emacs.face.doom-modeline-evil-visual-state/foreground   :yellow
   :emacs.face.doom-modeline-evil-replace-state/foreground  :red
   :emacs.face.doom-modeline-evil-operator-state/foreground :teal
   :emacs.face.doom-modeline-evil-emacs-state/foreground    :magenta

   ;; Line numbers
   :emacs.face.line-number/foreground              :base5
   :emacs.face.line-number-current-line/foreground :ui/fg

   ;; Search / highlight
   :emacs.face.lazy-highlight/background :ui/selection-bg
   :emacs.face.lazy-highlight/foreground :ui/fg
   :emacs.face.hl-line/background        :base2

   ;; Org
   :emacs.face.org-block/background            :base2
   :emacs.face.org-block-begin-line/foreground :syntax/comment
   :emacs.face.org-block-begin-line/background :base2
   :emacs.face.org-hide/foreground             :ui/bg

   ;; Completion
   :emacs.face.company-box-background/foreground :ui/fg
   :emacs.face.company-box-background/background :ui/bg-alt

   ;; Markdown
   :emacs.face.markdown-link-face/foreground   :ui/link
   :emacs.face.markdown-italic-face/foreground :violet
   :emacs.face.markdown-bold-face/foreground   :syntax/function})
