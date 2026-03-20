# themes

Unified theming engine for the config repo. A single palette file drives all
applications via a Clojure/Babashka pipeline — no external template tools.

## Usage

Select a theme by setting `THEME` in `mise.local.toml`, then redeploy:

```toml
# mise.local.toml
THEME = "one"
```

```fish
paur up themes   # regenerates all app configs from the selected palette
```

The `doom-` prefix is accepted for backwards compatibility (`doom-one` == `one`).

## Architecture

```
palettes/<name>.clj          palette hex values + terminal colors + ui overrides
       ↓
theme_schema.clj             default semantic role → palette key mappings
       ↓
theme_core/resolve-theme     deep-merges ui, resolves all refs and color exprs
       ↓
theme_core/resolver          (fn [role]) → hex string, falls through ui→terminal→palette
       ↓
color_maps/<app>.clj         maps app-specific keys to resolved colors
       ↓
generators/<app>.clj         data-driven: iterates color map, emits app config text
       ↓
package.clj / stage          spits files into build dir, deploys to ~/.config/
```

Color math (lighten, darken, mix, alpha, saturate, rotate-hue) is available in
palette and ui definitions via `theme-core` constructors.

## Palette structure

Each palette file defines three maps:

**`:palette`** — raw hex values. Base shades `base0`–`base8` run dark→light.
Named colors: `grey`, `red`, `orange`, `yellow`, `green`, `teal`, `blue`,
`dark-blue`, `cyan`, `dark-cyan`, `magenta`, `violet`.

**`:terminal`** — ANSI 16-color assignments. Keys: `black`, `red`, `green`,
`yellow`, `blue`, `magenta`, `cyan`, `white` and their `bright-*` variants.
Values are keyword refs into `:palette`.

**`:ui`** — semantic role overrides. Deep-merged into schema defaults before
resolution. Only needs to specify departures from the defaults.

All palette keys (`base0`–`base8`, named colors) pass through to `theme.edn`
and are available to color maps via `(r :violet)`, `(r :base3)`, etc.

## Applications covered

| App | Output file | Description |
|-----|-------------|-------------|
| wezterm | `~/.config/wezterm/colors.lua` | Colors + fonts + tab bar |
| kitty | `~/.config/kitty/current-theme.conf` | 16-color palette + UI chrome |
| scroll WM | `~/.config/scroll/colors.conf` | Border + bar colors |
| fzf | `~/.config/fish/conf.d/fzf-colors.fish` | `FZF_DEFAULT_OPTS` color flags |
| fish | `~/.config/fish/fish-theme.fish` | Universal color variables |
| nvim | `~/.config/nvim/colors/doom.lua` | Standalone Lua colorscheme |
| waybar | `~/.config/waybar/style.css` | CSS variables |
| qutebrowser | `~/.config/qutebrowser/colors.py` | Python color assignments |
| qutebrowser CSS | `~/.config/qutebrowser/user.css` | CSS custom properties + overrides |
| swaylock | `~/.config/swaylock/config` | Lockscreen colors |
| theme.edn | `~/.config/theme.edn` | Resolved UI map for runtime consumers |

Runtime consumers (`scroll-which-key`, `scroll-palette`) read `theme.edn` at
startup with `clojure.edn/read-string` — no extra dependencies.

## Available themes

60+ palettes in `themes/src/palettes/`. Run `paur up themes` with an unknown
`THEME` value to see the full list.

A selection: `one`, `one-light`, `badger`, `laserwave`, `outrun-electric`,
`tokyo-night`, `dracula`, `nord`, `nord-light`, `gruvbox`, `gruvbox-light`,
`solarized-dark`, `solarized-light`, `monokai-pro`, `monokai-classic`,
`monokai-spectrum`, `palenight`, `challenger-deep`, `moonlight`, `horizon`,
`ayu-dark`, `ayu-mirage`, `material`, `material-dark`, `oceanic-next`, ...

## Adding a new palette

Create `themes/src/palettes/<name>.clj`:

```clojure
(ns palettes.my-theme)

(def theme
  {:meta {:name "my-theme" :description "My Theme"}

   :palette
   {:base0 "#..." :base1 "#..." :base2 "#..." :base3 "#..."
    :base4 "#..." :base5 "#..." :base6 "#..." :base7 "#..." :base8 "#..."
    :fg-alt "#..." :bg-alt "#..." :fg "#..." :bg "#..."
    :grey "#..." :red "#..." :orange "#..." :yellow "#..."
    :green "#..." :teal "#..." :blue "#..." :dark-blue "#..."
    :cyan "#..." :dark-cyan "#..." :magenta "#..." :violet "#..."}

   :terminal
   {:black :bg :red :red :green :green :yellow :yellow
    :blue :blue :magenta :magenta :cyan :cyan :white :fg
    :bright-black :grey :bright-red :red :bright-green :green
    :bright-yellow :yellow :bright-blue :blue :bright-magenta :violet
    :bright-cyan :teal :bright-white :base8}

   :ui
   {;; Only override what differs from schema defaults
    :keyword :blue
    :string  :green
    ...}})
```

Then register it in `palettes.clj` (require + add to `all` vector).
