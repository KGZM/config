#!/bin/bash
## Buildah script template for use with a Quadlet .build unit.
##
## Reference in your .build unit:
##   [Build]
##   ImageTag=%N
##   Exec=/path/to/this/script.sh
##
## NOTE: It is unclear whether Quadlet exposes the ImageTag value as an
## environment variable when invoking Exec=. Until confirmed, hardcode the
## image name to match ImageTag= in the unit, or parameterise via a wrapper.
##
## Requires: buildah

set -euo pipefail

IMAGE_NAME="${IMAGE_NAME:-my-image}"

# --- BASE ---
ctr=$(buildah from fedora:43)

# Clean up the working container on exit (success or failure)
trap 'buildah rm "$ctr" 2>/dev/null || true' EXIT

# --- BUILD STEPS ---
# Use buildah run for commands that modify the container filesystem.
# Prefer --network=none where possible to keep builds reproducible.

buildah run "$ctr" -- dnf install -y \
    neovim \
    fish \
    && dnf clean all

# --- METADATA ---
buildah config \
    --label "org.opencontainers.image.title=$IMAGE_NAME" \
    --cmd '["fish"]' \
    "$ctr"

# --- COMMIT ---
buildah commit "$ctr" "$IMAGE_NAME"

## buildah rm is handled by the trap above.
