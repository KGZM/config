# PipeWire Graph Navigator

## Problem

`pavucontrol`, `helvum`, `patchage`, `qjackctl` — all visual graph tools that
require a birds-eye view of the entire node graph. Overkill for the common
case: "can my DAW hear my browser."

`pw-link`, `pw-cli`, `pactl` — completely unusable without knowing exact node
and port names ahead of time.

## Two Viable Approaches

### 1. Fish completions for `pw-link`

The 80/20 solution. Dynamic completions that query the live graph:

- Tab-complete source node → source port → destination node → destination port
- Completion descriptions include current connection state:
  `Chromium:output_FL — connected to PipeWire-ALSA`
  `Chromium:output_FL — unconnected`
- Fish's completion search + description display makes the graph state visible
  just by tabbing through options
- May be sufficient for all common workflows without a TUI at all

**Effort:** afternoon project.

### 2. Ranger-style TUI

For complex patching sessions. Miller-column navigation:

- Left column: all nodes
- Middle column: ports of selected node
- Right column: what those ports are connected to
- Navigate left/right to traverse the graph
- `j`/`k` to move within a column
- Fuzzy jump: select a port, hit a binding, fzf over all compatible
  ports across all nodes, confirm → `pw-link` fires
- `pw-unlink` on current connection to disconnect

Mental model: ranger for the audio graph. You're always oriented —
node → port → connection — and you can traverse in any direction.

**Effort:** weekend project.

## Notes

- Both approaches use `pw-link --list` for graph state, `pw-link`/`pw-unlink`
  for mutations
- Nothing like this exists in the ecosystem — people use visual tools or suffer
  through the CLI
- Fish completions are the right first step; TUI if completions prove
  insufficient for complex routing
