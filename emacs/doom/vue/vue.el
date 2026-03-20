;;; package --- Vue Mode?!
;;; vue/vue.el -*- lexical-binding: t; -*-
;;; Commentary:
;;; Code:


(defun kgzm/create-vue-mode ()
  "Make the mode!"
  (define-derived-mode vue-mode web-mode "Vue")
  (add-to-list 'auto-mode-alist '("\\.vue\\'" . vue-mode))
  (add-hook 'vue-mode-hook #'kgzm/init-vue-mode)
  )

(defun kgzm/init-vue-mode ()
  "Set up the LSP etc."
  (lsp-deferred)
  )

(provide 'vue)
;;; vue.el ends here
