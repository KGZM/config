;;; astro.el -*- lexical-binding: t; -*-
;;
;; Copyright (C) 2023 Kobie Maitland
;;
;; Author: Kobie Maitland <kobie.maitland@gmail.com>
;; Maintainer: Kobie Maitland <kobie.maitland@gmail.com>
;; Created: January 22, 2023
;; Modified: January 22, 2023
;; Version: 0.0.1
;; Keywords: abbrev bib c calendar comm convenience data docs emulations extensions faces files frames games hardware help hypermedia i18n internal languages lisp local maint mail matching mouse multimedia news outlines processes terminals tex tools unix vc wp
;; Homepage: https://github.com/kgzm/astro
;; Package-Requires: ((emacs "24.3"))
;;
;; This file is not part of GNU Emacs.
;;
;;; Code:


(defun kgzm/create-astro-mode ()
  "Make the mode!"
  (define-derived-mode astro-mode web-mode "Astro")
  (add-to-list 'auto-mode-alist '("\\.astro\\'" . astro-mode))
  (add-hook 'astro-mode-hook #'kgzm/init-astro-mode))

(defun kgzm/init-astro-mode ()
  "Set up the LSP etc."
  (lsp-deferred))


(provide 'astro)
;;; astro.el ends here
