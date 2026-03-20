;;; $DOOMDIR/config.el -*- lexical-binding: t; -*-

;; Place your private configuration here! Remember, you do not need to run 'doom
;; sync' after modifying this file!


;; user-full-name and user-mail-address are intentionally unset here — Emacs
;; picks them up from gitconfig, which paur deploys via vcs/git.

;; Doom exposes five (optional) variables for controlling fonts in Doom. Here
;; are the three important ones:
;;
;; + `doom-font'
;; + `doom-variable-pitch-font'
;; + `doom-big-font' -- used for `doom-big-font-mode'; use this for
;;   presentations or streaming.
;;
;; They all accept either a font-spec, font string ("Input Mono-12"), or xlfd
;; font string. You generally only need these two:
;; (setq doom-font (font-spec :family "monospace" :size 12 :weight 'semi-light)
;;       doom-variable-pitch-font (font-spec :family "sans" :size 13))

(setq doom-font "Iosevka Term Light-16:pixels")
(setq doom-variable-pitch-font (font-spec :family "Iosevka Aile" :size 16 :weight 'normal))
(setq doom-serif-font (font-spec :family "Iosevka Slab" :size 16 :weight 'normal))
;; There are two ways to load a theme. Both assume the theme is installed and
;; available. You can either set `doom-theme' or manually load a theme with the
;; `load-theme' function. This is the default:
(load! "current-theme")

(defun paur/reload-theme ()
  "Reload the current generated theme."
  (interactive)
  (load (expand-file-name "current-theme" doom-user-dir) nil t))
(setq doom-themes-padded-modeline t)
(custom-set-faces
 '(ts-fold-replacement-face ((t (:foreground unspecified :box nil :inherit font-lock-comment-face :weight light)))))
(setq custom-safe-themes
      '("da53441eb1a2a6c50217ee685a850c259e9974a8fa60e899d393040b4b8cc922"
        "8621edcbfcf57e760b44950bb1787a444e03992cb5a32d0d9aec212ea1cd5234"
        "d47f868fd34613bd1fc11721fe055f26fd163426a299d45ce69bef1f109e1e71"
        "1d5e33500bc9548f800f9e248b57d1b2a9ecde79cb40c0b1398dec51ee820daf"
        "7a7b1d475b42c1a0b61f3b1d1225dd249ffa1abb1b7f726aec59ac7ca3bf4dae" default))

;; If you use `org' and don't want your org files in the default location below,
;; change `org-directory'. It must be set before org loads!
(setq org-directory "~/org/")

(after! org
  (setq org-capture-templates
        '(("t" "Thought" entry (file+headline "~/org/inbox.org" "Thoughts")
           "* %?\n%T\n" :kill-buffer t))))

;; This determines the style of line numbers in effect. If set to `nil', line
;; numbers are disabled. For relative line numbers, set this to `relative'.
(setq display-line-numbers-type nil)


;; Here are some additional functions/macros that could help you configure Doom:
;;
;; - `load!' for loading external *.el files relative to this one
;; - `use-package!' for configuring packages
;; - `after!' for running code after a package has loaded
;; - `add-load-path!' for adding directories to the `load-path', relative to
;;   this file. Emacs searches the `load-path' when you load packages with
;;   `require' or `use-package'.
;; - `map!' for binding new keys
;;
;; To get information about any of these functions/macros, move the cursor over
;; the highlighted symbol at press 'K' (non-evil users must press 'C-c c k').
;; This will open documentation for it, including demos of how they are used.
;;
;; You can also try 'gd' (or 'C-c c d') to jump to their definition and see how
;; they are implemented.

;; (after! flycheck
;;   (map! :leader
;;         (:prefix-map ("c" . "code")
;;                      "x" flycheck-command-map)))

;; (after! lsp (lsp-treemacs-sync-mode 1))
;; (progn
;;   (load! "vue/vue.el")
;;   (kgzm/create-vue-mode))

(progn
  (load! "astro/astro.el")
  (kgzm/create-astro-mode))

(setq lsp-rust-analyzer-experimental-proc-attr-macros t)
(setq lsp-rust-analyzer-proc-macro-enable t)
(setq lsp-enable-indentation nil)

;; in ~/.doom.d/config.el

;; disable additional bindings so they aren't bound when the package loads
;; (setq evil-cleverparens-use-additional-bindings nil)

;; after the package loads we do the following:
(after! evil-cleverparens
  ;; turn on the "additional-bindings" so that when we call `evil-cp-set-additional-bindings` it will bind keys
  (setq evil-cleverparens-use-additional-bindings t)
  (unless window-system
    ;; when we're in the terminal, delete the bindings for M-[ and M-] from the alist of additional bindings
    (setq evil-cp-additional-bindings (assoc-delete-all "M-[" evil-cp-additional-bindings))
    (setq evil-cp-additional-bindings (assoc-delete-all "M-]" evil-cp-additional-bindings)))
  ;; bind all the keys listed in evil-cp-additional-bindings
  (evil-cp-set-additional-bindings))

(after! evil-org
  (remove-hook 'org-tab-first-hook #'+org-cycle-only-current-subtree-h))

(setq evil-respect-visual-line-mode t)

(set-docsets! 'go-mode "Go")

(use-package! gptel
  :config

  )

(setq gptel-default-mode 'org-mode)
(setq gptel-track-media t)

(setq! gptel-api-key (getenv "OPENAI_API_KEY"))
(gptel-make-gemini "Gemini" :key (getenv "GEMINI_API_KEY") :stream t)

(after! eglot
  :config
  (add-to-list 'eglot-server-programs
               '(typescript-tsx-mode . ("typescript-language-server" "--stdio"))))
;; place the function here

(after! cider
  :config
  (setq cider-font-lock-dynamically t))


(setq lispyville-key-theme
      '((operators normal) c-w (prettify insert)
        (atom-movement t) slurp/barf-lispy
        additional additional-insert
        additional-motions additional-wrap
        text-objects commentary))

(setq lispy-key-theme '())

(map! :after (lispy lispyville)
      :map lispy-mode-map
      :i "("   #'lispy-parens
      :i ")"   #'lispy-right-nostring
      :i "["   #'lispy-brackets
      :i "]"   #'lispy-close-square
      :i "{"   #'lispy-braces
      :i "}"   #'lispy-close-curly
      :i "\""  #'lispy-quotes
      :i "DEL" #'lispy-backward-delete)

(setq rmh-elfeed-org-files '("~/org/rss.org"))
(add-hook 'elfeed-search-mode-hook #'elfeed-update)
(setq eglot-code-action-indicator "👀")

(setq fringe-mode '(nil . 0))

;; (setq vi-tilde-fringe-mode-set-explicitly t)

(setq typescript-indent-level 2)
(setq web-mode-markup-indent-offset 2)
(setq magit-todos-insert-after '(bottom))

;; local.el is not tracked — use it for host-specific settings
(load! "local" nil t)
