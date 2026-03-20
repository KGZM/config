# BEEF — Window Manager Design Notes

Accumulated grievances with the current scroll/sway/i3 model and the design
that would actually fix them. Eventual target: Janet on River (or a full Janet
compositor).

## Holey Modes

i3/sway/scroll modes are overlays — unbound keys fall through to the focused
client. This means modes aren't really modes, they're temporary extra binding
layers. It forces super-as-persistent-modifier because without it you can't
tell what the WM consumed vs passed through.

**Fix:** Full modes. Unbound keys go nowhere. The mode owns all input until
explicitly exited. No ambiguity, no super required for everything.

## Super as Modifier is a Laptop Problem

On a Sofle with Miryoku, layers are cheap and thumb clusters handle modifiers
— the friction mostly disappears. On a laptop keyboard, `super+space` to enter
leader is nowhere near as accessible as just tapping `space`. The whole
chord-based binding model is a QWERTY laptop keyboard problem.

**Fix:** Modal UX where normal mode is command mode and passthrough is the
exception, entered explicitly. Simple tap to enter command mode, not a chord.

## Mini Apps as Modes

Modes with full input ownership are TUI apps without a terminal. A resize mode
you live in for a few seconds — enter it, see a live overlay showing window
dimensions updating as you tap hjkl, exit when done. Volume mode with a little
bar. Which-key falls out naturally because every mode already knows its own
bindings.

No separate process, no IPC roundtrip, no subprocess polling. The mode *is*
the UI. The whole system starts to feel like Emacs — modes with state,
self-describing keybindings, UI as a first-class output of the WM.

## Output Placement is a Subtraction Problem

`wl_output` positions are absolute coordinates in a global logical pixel space.
Placing displays requires manual geometry math. Gaps are real dead zones.
Mismatched display heights create unreachable coordinate regions.

**Fix:** A placement engine that thinks in adjacency relationships ("ZSD goes
right of laptop, stacked") and computes absolute coordinates from connected
output metadata (native res + scale → logical dimensions). The engine queries
the compositor for current scale/mode, never requires manual scale declaration.

## Screen Edges are Openings, Not Portals

The Wayland global coordinate space means screen edges are just gaps between
rectangles. Moving a cursor off the right edge of the laptop falls into
whatever coordinate happens to be there.

**Fix:** Portal model. Edges are declared adjacency relationships. Cursor
hitting an edge gets warped to the correct position on the adjacent output.
The physical coordinate layout becomes an implementation detail nobody sees.
Fullscreen/gaming disables portals for that output — or hold super to
temporarily open all portals and escape a trapped cursor.

## Terminal-WM Integration

Full modal UX breaks down if command mode captures keys that apps need. Emacs
handles this internally (evil mode, special buffers are still evil-aware). At
the WM level there's no equivalent — you either pass everything through or
capture everything.

**Fix:** A terminal emulator that is WM-mode-aware. The terminal negotiates
with the WM over key ownership based on what's running inside it. `hjkl` in
command mode means "focus pane" at the WM level, or "scroll buffer" at the
terminal level, or "navigate completion menu" inside a TUI — the terminal/WM
together have enough context to know which applies. Nothing in the current
Wayland ecosystem does this.

## Animations Should Respect the Spatial Model

Scroll's current animations do a 2D grow/shrink for window open/close — a
PowerPoint transition that breaks the mental model of an infinite canvas.

If windows live at positions on a persistent canvas, new windows should feel
like they were always there just off-screen:
- **New window fits in current view** → slides in from off-screen edge
- **New window doesn't fit** → viewport scrolls to reveal it where it landed
- **Window closes** → others close the gap, no shrink animation

The animation should reinforce the spatial model, not contradict it.

## Trailmarks Are Single-Instance

The same window can't appear in a trailmark more than once. If you mark a
window as part of a trail, you can't have it appear at two different points in
that trail's history. Limits the usefulness of trails for "return to context"
workflows.

## Numeric Workspaces Are Output-Coupled

Hitting a workspace number can snatch you to another monitor if that workspace
lives there. Expected: workspace numbers are relative to the current output.
Actual: they're global. Disorienting.

Deeper issue: numeric workspaces are the wrong primitive entirely. Named
workspaces should be first-class — named by *purpose* not by *number*. You
shouldn't have to remember that workspace 4 is "music" and workspace 7 is
"comms".

## Tags Over Workspaces

Prefer a tag model — windows have tags, you show/hide sets of tags rather than
switching between mutually exclusive workspaces. In a 2D tiling layout this
gets interesting: do you maintain one super-layout and show/hide each tag's
windows/containers within it? Potentially gnarly but also potentially very
powerful — your layout is persistent and tags are filters over it.

## Window Provenance / Reason for Existence

Want to tag a window with *why it exists* — what task, project, or context
spawned it — and be able to surface that later. Basic organizational
metadata that no WM tracks. Would make the "thousand terminals" problem
tractable: instead of guessing what each terminal was for, you know.

Purpose should propagate through the spawn graph — a window spawned while a
purposeful window is focused inherits that purpose automatically. Terminal opens
nvim, nvim opens a commit editor, everything inherits the same root purpose
without manual tagging. The WM already knows process lineage, it just never
does anything with it. Manual override for deliberate context breaks; automatic
inheritance as the default.

## Terminal Explosion Problem

Always end up with too many terminals. Tabs help but break down the moment you
need to see two things at once — two tabs can't be visible simultaneously
without splitting into separate windows, losing the tab grouping context.

The real fix requires tight integration between the WM, the terminal emulator,
and the terminal multiplexer:
- Split a tab out to its own window when you need side-by-side
- Pull it back into a tab when you're done
- Collect scattered terminals back together by provenance/tag
- The WM knows the terminal's internal structure; the terminal knows the WM's
  layout state

Currently these are three separate programs with no shared model. The custom
terminal as WM-mode integration point (see above) is the same piece of
infrastructure that solves this — if the terminal and WM share state, tab↔window
fluidity becomes a first-class operation.

## HUD / Status Bar

`hud/bar/bar.bb` is a working kitty panel bar replacing waybar. Currently
deployed and running. Known issues to address:

**System tray** — kitty panels can't host a system tray (requires SNI/
StatusNotifierItem protocol). Decision: eliminate the system tray entirely.
nm-applet replaced by raw nmcli (auto-reconnect and keychain work headless).
"Minimize to tray" apps (Steam, Discord, Stremio) replaced by scratchpad.

Instead of a tray: a **system drawer** — a summoned overlay (binding →
focused centered window) showing system controls (network, volume, power,
battery) + background apps (scratchpadded windows). Keyboard navigable,
dismiss on escape. Like iOS control center but intentional. Fits the
mini-apps-as-modes model.

SNI/StatusNotifierItem is a complex DBus protocol — look for an off-the-shelf
component rather than implementing it. Candidates: ironbar (modular, tray
module potentially reusable), sfwbar. But for this specific use case the
protocol may not be needed at all — background app management is just
scratchpad UX, not a tray protocol problem.

**Two classes of WM UI — tiles and overlays.**

*Overlays* are transient, non-participatory — which-key, volume HUD,
notifications. They're commentary on the layout, not participants in it.
They appear, inform, disappear. No layout interaction.

*Tiles* are participants in the layout conversation. They occupy real space,
interact with the scrolling paradigm, and can *become* other windows.

The general pattern: **placeholder tiles that transform into their content.**
The WM UI and the app UI share the same space rather than fighting over it.

---

**The System Drawer — two valid modes of existence.**

Contents: system controls (network, volume, power, battery) + back-burnered
windows (Steam, Discord, Stremio, anything scratchpadded). Replaces the
system tray entirely. Think GNOME's top-panel drawer but intentional and
keyboard-driven.

*As an overlay:* slides down over the current layout like GNOME's system
menu. Covers content, doesn't disturb layout. Fast to summon and dismiss.
Good for quick system interactions — change volume, check battery, glance at
what's running.

*As a tile:* occupies a real column in the scroll layout. Summon it and it
slides in alongside your work. Select a background app and it *becomes* that
window in-place — space already reserved, no layout shift. The scratchpad
isn't a pocket dimension outside the layout, it's a portal tile inside it.

Both variants are the same drawer, same contents, different relationship to
the layout. Possibly user-selectable, possibly context-dependent (overlay
when in default mode, tile when explicitly docking it).

**Guest windows.** In a single-workspace tag-based layout, back-burnered
windows are always "present" but untagged/hidden. Summoning one makes it
a guest in the current view — visible, focusable, but not a permanent
resident. A dedicated "banish" binding returns it to the back burner without
closing it. Summon → interact → banish. Clean, intentional, no zombie
windows accumulating in corners.

---

**The launcher tile (already implemented in `launcha`).** Opens as a foot
window running fzf in a tile — not an overlay. Predicts where the launched
window will appear. If the target is a terminal app, execs directly into it,
*becoming* the app with no intermediate window. The launcher is a promise of
a window that fulfills itself.

In a traditional dynamic tiling WM this is rough — the tile might be a tiny
slice wherever the next window lands. In a scroller it just moves things
over. The layout is always accommodating.

**Polling** — currently polls everything on a 1s loop. Should be purely
event-driven:
- Scroll IPC subscription: `window`, `workspace`, `mode` events → re-render
- PulseAudio: `pactl subscribe` for volume changes
- UPower for battery state changes
- Time: fire render at next minute boundary, not every second
- Poll only what has no subscription mechanism (temp, brightness)
- Re-render only when state actually changes — no spurious redraws

**Mode feedback** — bar already has the subscription infrastructure; adding
`mode` to the scroll IPC subscription gives per-output mode display for free,
partially addressing the which-key multi-output problem.

**Which-key multi-output** — which-key panel is a single kitty window, always
on one output. When focus is on a different output the panel is invisible.
Options explored: one panel per output (complex), move panel to focused output
(kitty OS panels can't be moved after creation). Real fix: WM owns its own
overlay rendering, per-output natively.

**WM should own status rendering** — both the bar and which-key are fighting
the architecture (kitty panels, IPC polling, SIGWINCH hacks). In the
Janet/River WM these are first-class compositor overlays, per-output
naturally, with direct access to WM state. No IPC roundtrip, no subprocess.

## MVP Spec — Minimum Viable BEEF

Goal: daily-drivable as fast as possible. Worse than scroll in some ways,
better in the ways that matter, malleable in all the ways scroll isn't.

**Layout**
- Single row scrolling layout (the scroll model, re-implemented)
- No workspaces — one infinite canvas per output
- Tags as the organizational primitive (filter over all windows)
- Windows laid out left-to-right in creation order within the visible tag set

**Window metadata (all collected at spawn time)**
- `app-name` — from Wayland protocol
- `title` — from Wayland protocol
- `pid` — from Wayland protocol, enables spawn graph
- `output` — which output the window was launched on
- `tags` — initially inherits from focused window, manually assignable
- `purpose` — inherits from focused window via spawn graph

**Input**
- Full modal keybindings — no holey modes, unbound keys go nowhere
- Normal mode is command mode, passthrough is explicit
- Existing `bindings.clj` DSL as the source of truth — compile to Janet data
- At minimum: focus, move, close, tag assignment, mode switching

**Decoration**
- Borders only, no titlebars
- Border color reflects focus state and current mode
- Themed via existing theming pipeline

**Existing clients unchanged**
- Bar (kitty panel) runs as-is
- Which-key runs as-is (multi-output problem deferred)
- Foot, kitty, wezterm as regular Wayland clients
- Mako for notifications
- Kanshi for output management

**Explicitly deferred**
- Terminal daemon / PTY ownership
- Portal edges
- Guest windows / drawer
- Animations
- Per-output which-key
- Trailmarks, marks, spaces (may never exist)
- Any form of workspace

The MVP is livable. Everything else is additive.

## Target Architecture

- **River** as the Wayland protocol server (handles compositor plumbing)
- **Janet** as the policy/layout/binding layer (fibers for async, PEG parser,
  pleasant to work with, fits the Lisp-flavored config repo)
- **Custom terminal** as the WM-mode integration point
- Scroll layout model re-implemented on top (it's good, just the binding/mode
  system that's broken)
