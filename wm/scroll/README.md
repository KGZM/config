# scroll

Wayland compositor forked from Sway, replacing traditional tiling with a
scrolling layout (à la PaperWM/Niri). Sway-compatible config with extensions.

## Why scroll over Niri

- Per-window independent content scaling
- Lua scripting API for customization
- Workspace scaling (zoom out to see everything)
- Overview and Jump modes for navigation
- Workspace splitting for ultrawide displays
- Trackpad/mouse scrolling through windows
- Animations via N-order Bezier curves
- Rounded borders, shadows, title bars, window dimming

## Layout

Two layout types: horizontal (columns) and vertical (rows), switching based on
monitor orientation. Transpose between layouts, control insertion points, focus
behavior, and alignment via mode modifiers.

## Availability

Packaged for Fedora, Arch (AUR: `sway-scroll`), NixOS. Requires Lua 5.4+ if
building from source.
