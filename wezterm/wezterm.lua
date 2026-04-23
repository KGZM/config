local wezterm = require("wezterm")
local act = wezterm.action
local mux = wezterm.mux
local config = wezterm.config_builder()
local tc = require("colors")
local is_linux = wezterm.target_triple:find("linux") ~= nil

-- ── Leader ────────────────────────────────────────────────────────────────────

config.leader = { key = "b", mods = "CTRL", timeout_milliseconds = 5000 }

wezterm.on("update-right-status", function(window, _pane)
	-- Left: workspace name only, hidden when "default"
	local ws = window:mux_window():get_workspace()
	local left = ""
	if ws ~= "default" then
		left = wezterm.format({
			{ Background = { Color = tc.bar_bg } },
			{ Foreground = { Color = tc.status_accent } },
			{ Text = " " .. ws },
			{ Foreground = { Color = tc.dim_fg } },
			{ Text = " " .. tc.sep_major },
		})
	end
	window:set_left_status(left)

	-- Right: LEADER indicator only
	-- (clock commented out for reference: wezterm.strftime("%A %Y-%m-%d %I:%M %p"))
	local right = ""
	if window:leader_is_active() then
		right = wezterm.format({
			{ Background = { Color = tc.bar_bg } },
			{ Foreground = { Color = tc.status_accent } },
			{ Text = " LEADER " },
		})
	end
	window:set_right_status(right)
end)

-- Tab bar: flat style, no numbers, colored by state, dot-separated.
-- Separator is a suffix on each non-last tab to avoid double-spacing.
wezterm.on("format-tab-title", function(tab, tabs, _panes, _config, hover, max_width)
	local is_first = tabs[1].tab_id == tab.tab_id
	local is_last = tabs[#tabs].tab_id == tab.tab_id
	local reserved = (is_first and 1 or 0) + (is_last and 1 or 3)
	local title = wezterm.truncate_right(tab.active_pane.title:gsub("%s+", " "), max_width - reserved)
	local fg = tc.dim_fg
	if tab.is_active then
		fg = tc.string_fg
	elseif hover then
		fg = tc.status_fg
	end
	local result = {
		{ Background = { Color = tc.bar_bg } },
		{ Foreground = { Color = fg } },
		{ Text = (is_first and " " or "") .. title },
	}
	if not is_last then
		table.insert(result, { Foreground = { Color = tc.dim_fg } })
		table.insert(result, { Text = " " .. tc.sep_minor .. " " })
	else
		table.insert(result, { Text = " " })
	end
	return result
end)

wezterm.on("format-window-title", function(tab, pane, tabs, _panes, _config)
	return tab.active_pane.title
end)

-- ── Appearance ────────────────────────────────────────────────────────────────

config.colors = {
	foreground = tc.foreground,
	background = tc.background,
	cursor_bg = tc.cursor_bg,
	cursor_fg = tc.cursor_fg,
	selection_bg = tc.selection_bg,
	selection_fg = tc.selection_fg,
	ansi = tc.ansi,
	brights = tc.brights,
	compose_cursor = "orange",
	tab_bar = {
		background = tc.tab_bar_bg,
		active_tab = { bg_color = tc.tab_active_bg, fg_color = tc.tab_active_fg },
		inactive_tab = { bg_color = tc.tab_inactive_bg, fg_color = tc.tab_inactive_fg },
		inactive_tab_hover = { bg_color = tc.tab_hover_bg, fg_color = tc.tab_hover_fg },
		new_tab = { bg_color = tc.tab_inactive_bg, fg_color = tc.tab_inactive_fg },
	},
}
config.font = wezterm.font_with_fallback(tc.fonts)
config.font_size = tc.font_size
config.adjust_window_size_when_changing_font_size = false
config.window_padding = {
	left = 0,
	right = 0,
	top = 0,
	bottom = 0,
}

config.use_fancy_tab_bar = false
config.show_new_tab_button_in_tab_bar = false
config.hide_tab_bar_if_only_one_tab = false
config.tab_max_width = 48

-- ── QuickSelect ───────────────────────────────────────────────────────────────

-- Prioritise home-row keys on both hands (QWERTY)
config.quick_select_alphabet = "asdfjklghqwertyuiopzxcvbnm"
config.quick_select_patterns = {
	"[0-9a-f]{7,40}", -- git hashes
}

-- ── Mux ───────────────────────────────────────────────────────────────────────

config.unix_domains = {
	{ name = "unix" },
	-- Connect to wezterm-mux-server running inside a devbox container.
	-- proxy_command pipes the mux protocol over stdio via podman exec —
	-- no port forwarding or TLS needed, works across the Podman VM boundary.
	{
		name = "devbox",
		proxy_command = { "podman", "exec", "-i", "devbox", "wezterm", "cli", "proxy" },
	},
}

-- ── Misc ──────────────────────────────────────────────────────────────────────

config.front_end = "OpenGL"
config.max_fps = 180
-- temporarily falsify to try to fix numbat
config.enable_kitty_keyboard = false
config.quit_when_all_windows_are_closed = true
config.disable_default_key_bindings = true

-- Hint tiling WMs to use integral cell sizing (Linux/X11+Wayland only)
if is_linux then
	config.tiling_desktop_environments = {
		"X11 LG3D",
		"X11 bspwm",
		"X11 i3",
		"X11 dwm",
		"Wayland",
	}
	config.enable_wayland = true
end
-- ── Custom palette ────────────────────────────────────────────────────────────

local palette = {
	-- Panes
	{ label = "Split Right", action = act.SplitHorizontal({ domain = "CurrentPaneDomain" }) },
	{ label = "Split Down", action = act.SplitVertical({ domain = "CurrentPaneDomain" }) },
	{ label = "Zoom Pane", action = act.TogglePaneZoomState },
	{ label = "Close Pane", action = act.CloseCurrentPane({ confirm = true }) },
	-- Tabs
	{ label = "New Tab", action = act.SpawnTab("CurrentPaneDomain") },
	{ label = "Tab Navigator", action = act.ShowTabNavigator },
	{ label = "Close Tab", action = act.CloseCurrentTab({ confirm = true }) },
	-- Windows
	{ label = "New Window", action = act.SpawnWindow },
	{ label = "Toggle Fullscreen", action = act.ToggleFullScreen },
	-- Modes
	{ label = "Copy Mode", action = act.ActivateCopyMode },
	{ label = "Quick Select", action = act.QuickSelect },
	-- Config
	{ label = "Reload Config", action = act.ReloadConfiguration },
	-- Workspaces
	{
		label = "Rename Session",
		action = act.PromptInputLine({
			description = "Enter new name for session",
			action = wezterm.action_callback(function(window, pane, line)
				if line then
					mux.rename_workspace(window:mux_window():get_workspace(), line)
				end
			end),
		}),
	},
}

local function palette_choices()
	local choices = {}
	for i, item in ipairs(palette) do
		table.insert(choices, { id = tostring(i), label = item.label })
	end
	return choices
end

-- ── Key bindings ──────────────────────────────────────────────────────────────

config.keys = {
	-- Copy/paste
	{ key = "C", mods = "CTRL|SHIFT", action = act.CopyTo("Clipboard") },
	{ key = "V", mods = "CTRL|SHIFT", action = act.PasteFrom("Clipboard") },
	-- Font size
	{ key = "=", mods = "CTRL", action = act.IncreaseFontSize },
	{ key = "-", mods = "CTRL", action = act.DecreaseFontSize },
	{ key = "+", mods = "CTRL|SHIFT", action = act.ResetFontSize },
	-- Cancel leader
	{ key = "Escape", mods = "LEADER", action = act.Nop },
	-- Send Ctrl+b through (press leader twice)
	{ key = "b", mods = "LEADER|CTRL", action = act.SendKey({ key = "b", mods = "CTRL" }) },
	-- Tabs
	{ key = "c", mods = "LEADER", action = act.SpawnTab("CurrentPaneDomain") },
	{ key = "n", mods = "LEADER", action = act.ActivateTabRelative(1) },
	{ key = "p", mods = "LEADER", action = act.ActivateTabRelative(-1) },
	{ key = "x", mods = "LEADER", action = act.CloseCurrentTab({ confirm = true }) },
	-- Modes
	{ key = "[", mods = "LEADER", action = act.ActivateCopyMode },
	{ key = "f", mods = "LEADER", action = act.QuickSelect },
	{ key = "/", mods = "LEADER", action = act.Search({ CaseSensitiveString = "" }) },
	-- Debug
	{ key = "D", mods = "LEADER", action = act.ShowDebugOverlay },
	-- Pane navigation (vi-style)
	{ key = "h", mods = "LEADER", action = act.ActivatePaneDirection("Left") },
	{ key = "j", mods = "LEADER", action = act.ActivatePaneDirection("Down") },
	{ key = "k", mods = "LEADER", action = act.ActivatePaneDirection("Up") },
	{ key = "l", mods = "LEADER", action = act.ActivatePaneDirection("Right") },
	-- Tab switcher
	{
		key = "t",
		mods = "LEADER",
		action = wezterm.action_callback(function(win, pane)
			local tabs = win:mux_window():tabs()
			local choices = {}
			for i, tab in ipairs(tabs) do
				local panes = tab:panes_with_info()
				local active_title = ""
				local other_titles = {}
				for _, p in ipairs(panes) do
					local title = p.pane:get_title()
					if p.is_active then
						active_title = title
					else
						table.insert(other_titles, title)
					end
				end
				local label = i .. ": " .. active_title
				if #panes > 1 then
					label = label .. "  (" .. #panes .. " panes)  " .. table.concat(other_titles, " │ ")
				end
				table.insert(choices, { id = tostring(i - 1), label = label })
			end
			win:perform_action(
				act.InputSelector({
					title = "Switch Tab",
					choices = choices,
					fuzzy = true,
					action = wezterm.action_callback(function(w, p, id, _label)
						if id then
							w:perform_action(act.ActivateTab(tonumber(id)), p)
						end
					end),
				}),
				pane
			)
		end),
	},
	-- Tab switching (tmux-style)
	{ key = "1", mods = "LEADER", action = act.ActivateTab(0) },
	{ key = "2", mods = "LEADER", action = act.ActivateTab(1) },
	{ key = "3", mods = "LEADER", action = act.ActivateTab(2) },
	{ key = "4", mods = "LEADER", action = act.ActivateTab(3) },
	{ key = "5", mods = "LEADER", action = act.ActivateTab(4) },
	{ key = "6", mods = "LEADER", action = act.ActivateTab(5) },
	{ key = "7", mods = "LEADER", action = act.ActivateTab(6) },
	{ key = "8", mods = "LEADER", action = act.ActivateTab(7) },
	{ key = "9", mods = "LEADER", action = act.ActivateTab(8) },
	-- Workspace switcher
	{ key = "s", mods = "LEADER", action = act.ShowLauncherArgs({ flags = "FUZZY|WORKSPACES" }) },
	-- Mux attach/detach
	{ key = "a", mods = "LEADER", action = act.ShowLauncherArgs({ flags = "FUZZY|DOMAINS|WORKSPACES" }) },
	{ key = "d", mods = "LEADER", action = act.DetachDomain({ DomainName = "unix" }) },
	-- Built-in command palette
	{ key = "Space", mods = "LEADER|CTRL", action = act.ActivateCommandPalette },
	-- Custom palette
	{
		key = "Space",
		mods = "LEADER",
		action = act.InputSelector({
			title = "Palette",
			choices = palette_choices(),
			fuzzy = true,
			action = wezterm.action_callback(function(win, pane, id, _label)
				if id then
					win:perform_action(palette[tonumber(id)].action, pane)
				end
			end),
		}),
	},
}

-- Hack: force an initial size to trigger the Wayland 'configure' event
if is_linux then
	config.mux_enable_ssh_agent = false
	wezterm.on("gui-startup", function(cmd)
		local _, _, window = wezterm.mux.spawn_window(cmd or {})
		-- A tiny delay to let the Wayland surface "settle"
		wezterm.sleep_ms(50)
		window:gui_window():set_inner_size(1920, 1080)
	end)
end

return config
