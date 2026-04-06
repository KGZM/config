#!/usr/bin/env bash
# Bootstrap powr into the current environment.
# Used by the Containerfile and by mise tasks on a fresh machine.
#
# If POWR_SRC is set to a local directory, installs from there.
# Otherwise, clones from GitHub.
#
# Set POWR_SRC in mise.local.toml to use a local checkout:
#   [env]
#   POWR_SRC = "/path/to/powr"
set -euo pipefail

POWR_DIR=/opt/powr

if [ -n "${POWR_SRC:-}" ] && [ -d "$POWR_SRC" ]; then
    echo "bootstrap: using local powr from $POWR_SRC"
    cp -r "$POWR_SRC" "$POWR_DIR"
else
    echo "bootstrap: cloning powr from github"
    git clone https://github.com/kgzm/powr "$POWR_DIR"
fi

mise trust "$POWR_DIR"
mise install -C "$POWR_DIR"
bb -cp "$POWR_DIR/src" -m powr.core repo add "$POWR_DIR" --name powr
bb -cp "$POWR_DIR/src" -m powr.core up powr
