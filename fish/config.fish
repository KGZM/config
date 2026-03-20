if status is-interactive
    # atuin init fish --disable-up-arrow | source
    set fish_greeting
    set -x SHELL (status fish-path)
    fish_add_path ~/bin
    if not test -n "$INSIDE_EMACS"
        fish_hybrid_key_bindings
    else
        echo "I see you are in emacs."
        fish_default_key_bindings
    end
    if type -q zoxide
        zoxide init fish | source
    end
    if type -q systemctl
        abbr run systemd-run --user
        abbr ctl systemctl --user
        abbr jctl journalctl --user
    end
end
