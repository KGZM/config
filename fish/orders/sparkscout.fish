# Run sparkscout dev container
podman run -it --log-driver=none \
    --userns=keep-id \
    --hostname dev \
    (pmount -z ~/.claude (pwd)) \
    # (pmount -z /run/user/(id -u)/wayland-1) \
    # -e WAYLAND_DISPLAY=wayland-1 \
    # -e XDG_RUNTIME_DIR=/run/user/(id -u) \
    # --device /dev/dri \
    sparkscout fish
