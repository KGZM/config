#!/bin/bash
set -e

# Derive target username from HOME (e.g. /var/home/kgzm → kgzm) unless
# explicitly overridden via TARGET_USER environment variable.
TARGET_USER="${TARGET_USER:-$(basename "$HOME")}"

# Rename the placeholder user to match the host username if needed.
if ! id "$TARGET_USER" &>/dev/null 2>&1; then
    usermod -l "$TARGET_USER" user
    groupmod -n "$TARGET_USER" user 2>/dev/null || true
fi

exec /usr/bin/tini -- runuser -u "$TARGET_USER" -- "$@"
