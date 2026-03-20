# unbox

A minimal, Quadlet-based replacement for toolbox/distrobox. It focuses on persistent, restricted environments that share only what's necessary (Wayland, Pipewire) while keeping your host home directory isolated.

## Quadlet Templates

### `quadlet.container`

The template for running persistent environments. It supports two modes of operation:
1. **Isolated (Default):** Restricts the container's home to `~/containers/<name>`.
2. **Shared (Toolbox style):** Shares your entire host home directory.

Documentation for toggling these modes is included within the template file.

### `quadlet.image`

The template for building images. It supports:
- **Containerfile:** Point `BuildContext` or `File` to your recipe.
- **Buildah:** Use `Exec` to run a build script.

To use:
1. Copy `~/.local/share/unbox/templates/quadlet.image` to `~/.config/containers/systemd/<name>.image`.
2. Configure the build source.
3. Reload and start: `systemctl --user daemon-reload && systemctl --user start <name>-image.service`.

## Scripts

### `unbox init <container> [--image]`

Scaffolds a new environment by:
1. Creating the persistent home directory at `~/containers/<container>`.
2. Copying the `.container` template to `~/.config/containers/systemd/`.
3. (Optional) Copying the `.image` template if `--image` is provided.

After running `init`, you just need to edit the generated files and reload systemd.

### `unbox run <container> <command> [args...]`

Runs a command inside the specified container. If the container is a Quadlet-managed service and is not running, it will be started via `systemctl --user start`.

### `unbox enter <container>`

Enters an interactive shell inside the container (prefers `fish`, falls back to `bash` then `sh`).

### `unbox-export-bin <container> <binary> [export-name]`

Creates a wrapper at `~/.local/bin/<export-name>` that runs the binary inside the container via `unbox run`.

### `unbox-export-app <container> <binary> [--name "App Name"] [--icon icon-name]`

Creates a `.desktop` file at `~/.local/share/applications/<binary>-<container>.desktop` that launches the application via `unbox run`.
