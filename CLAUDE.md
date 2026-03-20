# Config Repo

Dotfiles and system config managed by **paur**, a custom fish-based package manager living in `paur/`.

## paur packages

Each subdirectory with a `package.fish` is a package. Use `_template/` as a starting point for new ones.

```
paur up [pkg...]        # build + deploy (no args = redeploy all)
paur down <pkg...>      # uninstall
paur diff <pkg...>      # diff deployed vs $HOME
paur list               # list deployed packages
paur verify <pkg...>    # verify deployed files match
```

### package.fish structure

```fish
set -g paur_depends     # space-separated list of dependency packages
set -g paur_tags        # optional tags

function stage
    # Copy files into $PAUR_STAGEDIR — paths are relative to $HOME
    install -D -m 644 "$PAUR_SRCDIR/foo" "$PAUR_STAGEDIR/.config/app/foo"
end

# Optional hooks: prereq, prepare, pre_install, post_install, pre_uninstall, post_uninstall
```

Available in `stage` and hooks:
- `$PAUR_SRCDIR` — package source directory
- `$PAUR_BUILDDIR` — temp build directory
- `$PAUR_STAGEDIR` — staging root (maps to `$HOME` on deploy)

Files are **copied** to `$HOME`, not symlinked.

## mise

- `mise.toml` — project config for the repo itself (tools: `usage`, `gomplate`; PATH for `paur/`)
- `mise.local.toml` — gitignored local overrides
- `mise/conf.d/devtools.toml` — tracked global tools, deployed to `~/.config/mise/conf.d/devtools.toml`

Machine-specific tools live in `~/.config/mise/config.toml` (untracked). `mise use -g` writes there.

## Conventions

- `*.local.toml` is gitignored — use for machine-specific env vars and secrets
- Tags group related packages (e.g., `paur up shell` to deploy all shell packages)
- `paur up` with no args redeploys everything currently deployed
