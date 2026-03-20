#!/usr/bin/env bash
# paur test suite — runs inside the paur-test container.
# Verifies correctness of paur operations and that no files outside
# paur's declared scope are touched (content, mode, or mtime).
set -euo pipefail

REPO=/repo
export HOME=/tmp/paur-home
export PAUR_CONFIG_ROOT="$REPO"
export PAUR_CACHE_ROOT="$HOME/.local/cache/paur"
export PAUR_DATA_ROOT="$HOME/.local/share/paur"
export THEME=doom-one
export PAUR_QUIET=1

mkdir -p "$HOME"

# Bypass the fish/mise wrapper — call bb directly with the right classpath.
paur() { bb -cp "$REPO/paur/src" "$REPO/paur/src/paur/core.bb" "$@"; }

# ── Canaries ──────────────────────────────────────────────────────────────────
# One canary file per directory tree that paur writes into, plus a root canary.
# Each is stamped with a past mtime (2020-01-01) so even a same-second write
# is caught by the mtime check.

declare -A CANARY_CS CANARY_MODE CANARY_MTIME

canary_create() {
  local rel="$1"
  local path="$HOME/$rel"
  mkdir -p "$(dirname "$path")"
  printf 'canary:%s\n' "$rel" >"$path"
  chmod 644 "$path"
  touch -t 202001010000 "$path"
  CANARY_CS[$rel]=$(sha256sum "$path" | cut -d' ' -f1)
  CANARY_MODE[$rel]=$(stat -c '%a' "$path")
  CANARY_MTIME[$rel]=$(stat -c '%Y' "$path")
}

# Root and every first-level dir paur is known to write under
canary_create ".canary"
canary_create ".config/.canary"
canary_create ".local/bin/.canary"
canary_create ".local/lib/.canary"
canary_create ".local/share/.canary"
canary_create ".local/cache/.canary"
# Spot-check a few subdirs paur manages directly
canary_create ".config/fish/.canary"
canary_create ".config/kitty/.canary"
canary_create ".config/nvim/.canary"
canary_create ".config/waybar/.canary"
canary_create ".config/scroll/.canary"
canary_create ".config/systemd/.canary"
# A canary directory with nested content — paur must not recurse into it
mkdir -p "$HOME/.config/canary-dir/subdir"
printf 'canary-dir-root\n' >"$HOME/.config/canary-dir/file.txt"
printf 'canary-dir-sub\n' >"$HOME/.config/canary-dir/subdir/file.txt"
touch -t 202001010000 "$HOME/.config/canary-dir/file.txt" \
  "$HOME/.config/canary-dir/subdir/file.txt" \
  "$HOME/.config/canary-dir/subdir" \
  "$HOME/.config/canary-dir"
CANARY_CS[".config/canary-dir/file.txt"]=$(sha256sum "$HOME/.config/canary-dir/file.txt" | cut -d' ' -f1)
CANARY_CS[".config/canary-dir/subdir/file.txt"]=$(sha256sum "$HOME/.config/canary-dir/subdir/file.txt" | cut -d' ' -f1)
CANARY_MODE[".config/canary-dir/file.txt"]=$(stat -c '%a' "$HOME/.config/canary-dir/file.txt")
CANARY_MODE[".config/canary-dir/subdir/file.txt"]=$(stat -c '%a' "$HOME/.config/canary-dir/subdir/file.txt")
CANARY_MTIME[".config/canary-dir/file.txt"]=$(stat -c '%Y' "$HOME/.config/canary-dir/file.txt")
CANARY_MTIME[".config/canary-dir/subdir/file.txt"]=$(stat -c '%Y' "$HOME/.config/canary-dir/subdir/file.txt")

# ── Test runner ───────────────────────────────────────────────────────────────

PASS=0
FAIL=0

ok() {
  printf '  ok   %s\n' "$1"
  PASS=$((PASS + 1))
}
fail() {
  printf '  FAIL %s\n' "$1"
  FAIL=$((FAIL + 1))
}

expect_ok() {
  local name="$1"
  shift
  local out
  if out=$("$@" 2>&1); then
    ok "$name"
  else
    fail "$name"
    printf '      cmd: %s\n' "$*"
    printf '%s\n' "$out" | sed 's/^/      /'
  fi
}

expect_fail() {
  local name="$1"
  shift
  local out
  if ! out=$("$@" 2>&1); then
    ok "$name (correctly failed)"
  else
    fail "$name (should have failed)"
    printf '      cmd: %s\n' "$*"
    printf '%s\n' "$out" | sed 's/^/      /'
  fi
}

# ── Infrastructure ────────────────────────────────────────────────────────────

echo "==> paur infrastructure"
expect_ok "test-alpha staging" paur up test-alpha
expect_ok "dep chain (gamma)" paur up test-gamma
expect_ok "verify after up" paur verify test-alpha
expect_ok "list shows package" bash -c 'bb -cp /repo/paur/src /repo/paur/src/paur/core.bb list | grep -q test-alpha'
expect_ok "diff (clean)" paur diff test-alpha
expect_ok "down" paur down test-alpha
expect_fail "prereq-fail" paur up prereq-fail
expect_fail "cycle detection" paur up circular-a

# ── Real packages ─────────────────────────────────────────────────────────────

echo "==> package staging"
expect_ok "themes" paur up themes
expect_ok "fish" paur up fish
expect_ok "kitty" paur up kitty
expect_ok "nvim" paur up nvim
expect_ok "wezterm" paur up wezterm
expect_ok "waybar" paur up waybar
expect_ok "qutebrowser" paur up qutebrowser
expect_ok "scroll" paur up scroll
expect_ok "swaylock" paur up swaylock
expect_ok "emacs" paur up emacs
expect_ok "mako" paur up mako
expect_ok "foot" paur up foot
expect_ok "launcha" paur up launcha
expect_ok "hud" paur up hud

# ── Foreign file detection ────────────────────────────────────────────────────

echo "==> foreign file detection"
# Set up: ensure test-alpha is down, then plant a foreign file at its path
paur down test-alpha >/dev/null 2>&1 || true
mkdir -p "$HOME/.config/test"
echo "i am a foreign file" >"$HOME/.config/test/hello.txt"

# Foreign files
expect_fail "--fail detects foreign file" paur up test-alpha --fail
expect_ok "--force overwrites foreign file" paur up test-alpha --force
expect_ok "--fail passes once file is tracked" paur up test-alpha --fail

# Orphans: deploy test-alpha fully, then shrink the staged set and run
# install-only (skips rebuild) so hello.txt becomes an orphan
paur down test-alpha >/dev/null 2>&1 || true
paur up test-alpha --force >/dev/null 2>&1 || true
rm -f "$PAUR_CACHE_ROOT/staged/test-alpha/files/.config/test/hello.txt"
expect_fail "--fail detects orphan" paur install test-alpha --fail
expect_ok "--force removes orphan" paur install test-alpha --force

# ── Canary verification ───────────────────────────────────────────────────────
# Must run after all paur operations so we catch any cumulative side-effects.

echo "==> canary check"
CANARY_FAIL=0
for rel in "${!CANARY_CS[@]}"; do
  path="$HOME/$rel"
  if [[ ! -e "$path" ]]; then
    fail "canary deleted: $rel"
    CANARY_FAIL=1
    continue
  fi
  cs=$(sha256sum "$path" | cut -d' ' -f1)
  mode=$(stat -c '%a' "$path")
  mtime=$(stat -c '%Y' "$path")
  if [[ "$cs" != "${CANARY_CS[$rel]}" ]]; then
    fail "canary content changed: $rel"
    CANARY_FAIL=1
  elif [[ "$mode" != "${CANARY_MODE[$rel]}" ]]; then
    fail "canary mode changed:    $rel  (was ${CANARY_MODE[$rel]}, now $mode)"
    CANARY_FAIL=1
  elif [[ "$mtime" != "${CANARY_MTIME[$rel]}" ]]; then
    fail "canary mtime changed:   $rel"
    CANARY_FAIL=1
  else
    ok "canary intact: $rel"
  fi
done

# ── Summary ───────────────────────────────────────────────────────────────────

echo ""
printf '%d passed, %d failed\n' "$PASS" "$FAIL"
[[ $FAIL -eq 0 ]]
