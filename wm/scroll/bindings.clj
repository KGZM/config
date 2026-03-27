
;; mods
(def shift :Shift)
(def ctrl :Ctrl)
(def alt :Alt)
(def super :Mod4)

;; movement keys
(def left  \h)
(def down  \j)
(def up  \k)
(def right  \l)


(def nested-focus-map
  (group
   "focus"
   (bind left "Focus left" "focus left" :exit-on-bind false)
   (bind down "Focus down" "focus down" :exit-on-bind false)
   (bind up "Focus up" "focus up" :exit-on-bind false)
   (bind right "Focus right" "focus right" :exit-on-bind false)))

(def move-mode-map
  (mode "m" "move"
        (bind "Escape" "" "mode \"default\"; scale_workspace reset"
              :hidden true
              :raw true)
        (bind "tab" "Overview" "scale_workspace overview"
              :flags ["no-repeat"]
              :exit-on-bind false)
        (bind "Shift+h" "Move left" "move left"
              :exit-on-bind false)
        (bind "Shift+j" "Move down" "move down"
              :exit-on-bind false)
        (bind "Shift+k" "Move up" "move up"
              :exit-on-bind false)
        (bind "Shift+l" "Move right" "move right"
              :exit-on-bind false)
        (bind "Shift+a" "Move first" "move beginning"
              :exit-on-bind false)
        (bind "Shift+e" "Move last" "move end"
              :exit-on-bind false)
        (bind "h" "Move left (stay)" "move left nomode"
              :exit-on-bind false)
        (bind "j" "Move down (stay)" "move down nomode"
              :exit-on-bind false)
        (bind "k" "Move up (stay)" "move up nomode"
              :exit-on-bind false)
        (bind "l" "Move right (stay)" "move right nomode"
              :exit-on-bind false)
        (bind "home" "Move first (stay)" "move beginning nomode"
              :exit-on-bind false)
        (bind "end" "Move last (stay)" "move end nomode"
              :exit-on-bind false)))

(def capture-mode-map
  (mode "$mod+c" "Capture"
        (bind "c" "Org capture" "exec emacsclient -c -e \"(org-capture)\"")
        (bind "s" "Screenshot output" "exec screenshot output")
        (bind "w" "Screenshot window" "exec screenshot window")
        (bind "r" "Screenshot region" "exec screenshot region")
        (bind "a" "Screenshot surface" "exec screenshot surface")
        (bind "i" "Screenshot immediate" "exec screenshot output" :exit-on-bind false)
        ))

(def zoom-mode-map
  (mode "z" "zoom"
        (bind "d" "Zoom in window" "scale_content incr -0.05"
              :exit-on-bind false)
        (bind "u" "Zoom out window" "scale_content incr 0.05"
              :exit-on-bind false)
        (bind "r" "Content zoom reset" "scale_content reset"
              :exit-on-bind false)
        (bind [shift "D"] "Zoom in workspace" "scale_workspace incr -0.05"
              :exit-on-bind false)
        (bind [shift "U"] "Zoom out workspace" "scale_workspace incr 0.05"
              :exit-on-bind false)
        (bind [shift "R"] "Reset workspace scale" "scale_workspace reset"
              :exit-on-bind false)
        (bind "tab" "Overview" "scale_workspace overview"
              :flags ["no-repeat"] :exit-on-bind false)
        nested-focus-map))

(def trailmark-mode-map
  (mode "t" "trailmark"
        (bind "j" "Next mark" "trailmark next"
              :exit-on-bind false)
        (bind "k" "Prev mark" "trailmark prev"
              :exit-on-bind false)
        (bind "t" "Toggle mark" "trailmark toggle")
        (bind "g" "Jump to mark" "trailmark jump"
              :flags ["no-repeat"])))

(def go-mode-map
  (mode "$mod+g" "go"
        (bind "g" "Jump to window" "jump"
              :flags ["no-repeat"])
        (bind "c" "Jump to container" "jump container"
              :flags ["no-repeat"])
        (bind "w" "Jump to workspace" "jump workspaces"
              :flags ["no-repeat"])
        (bind "f" "Jump to floating" "jump floating"
              :flags ["no-repeat"])
        (bind "s" "Jump to scratchpad" "scratchpad jump"
              :flags ["no-repeat"])
        (bind "t" "Jump to trail mark" "trailmark jump"
              :flags ["no-repeat"])))

(def power-mode-map
  (mode "$mod+q" "power" {:requires-super true}
        (bind "q"       "Lock Screen"     "exec swaylock -f")
        (bind "z"       "Mr Hand: Sleep"  "exec systemctl suspend")
        (bind "k"       "End Session"     "exec scrollnag -t warning -m 'End Session?' -B 'Yes, terminate session.' 'scrollmsg exit' -w 500 -e center -y overlay")
        (bind "Shift+k" "Shutdown System" "exec scrollnag -t warning -m 'Shutdown?!' -B 'Yes, shutdown system' 'systemctl poweroff' -w 500 -e center -y overlay")))


(def defaults
  (group
   "default bindings"
   (bind "$mod+Ctrl+Return" "Emergency terminal" "exec foot"
         :no-emit true)
   (bind "$mod+Shift+c" "Reload config" "reload"
         :no-emit true)
   (bind "$mod+Return" "Terminal" "exec wezterm start --always-new-process")
   (bind "$mod+Backspace" "Close window" "kill")
   (bind "$mod+p" "Launcher" "exec $menu")
   (bind "$mod+x" "Command palette" "exec scroll-palette-launch")
   (bind "$mod+Shift+x" "Exit scroll" "exec scrollnag -t warning -m 'You pressed the exit shortcut. Do you really want to exit scroll? This will end your Wayland session.' -B 'Yes, exit scroll' 'scrollmsg exit' -w 500 -e center -y overlay")
   (bind "$mod+tab" "Overview" "scale_workspace overview"
         :flags ["no-repeat"] :exit-on-bind false)
   (bind "$mod+Alt+h" "Focus output left" "focus output left")
   (bind "$mod+Alt+j" "Focus output down" "focus output down")
   (bind "$mod+Alt+k" "Focus output up" "focus output up")
   (bind "$mod+Alt+l" "Focus output right" "focus output right")

   (group "move windows"
          (bind "$mod+Ctrl+h" "Move left" "move left")
          (bind "$mod+Ctrl+j" "Move down" "move down")
          (bind "$mod+Ctrl+k" "Move up" "move up")
          (bind "$mod+Ctrl+l" "Move right" "move right")
          (bind "$mod+Ctrl+home" "Move first" "move beginning")
          (bind "$mod+Ctrl+end" "Move last" "move end")
          (bind "$mod+Shift+h" "Move left (stay)" "move left nomode")
          (bind "$mod+Shift+j" "Move down (stay)" "move down nomode")
          (bind "$mod+Shift+k" "Move up (stay)" "move up nomode")
          (bind "$mod+Shift+l" "Move right (stay)" "move right nomode")
          (bind "$mod+Shift+home" "Move first (stay)" "move beginning nomode")
          (bind "$mod+Shift+end" "Move last (stay)" "move end nomode"))

   (group "workspaces"
          (bind "$mod+1" "Workspace 1" "workspace number 1")
          (bind "$mod+2" "Workspace 2" "workspace number 2")
          (bind "$mod+3" "Workspace 3" "workspace number 3")
          (bind "$mod+4" "Workspace 4" "workspace number 4")
          (bind "$mod+5" "Workspace 5" "workspace number 5")
          (bind "$mod+6" "Workspace 6" "workspace number 6")
          (bind "$mod+7" "Workspace 7" "workspace number 7")
          (bind "$mod+8" "Workspace 8" "workspace number 8")
          (bind "$mod+9" "Workspace 9" "workspace number 9")
          (bind "$mod+0" "Workspace 10" "workspace number 10")
          (bind "$mod+Shift+1" "Move to ws 1" "move container to workspace number 1; workspace number 1")
          (bind "$mod+Shift+2" "Move to ws 2" "move container to workspace number 2; workspace number 2")
          (bind "$mod+Shift+3" "Move to ws 3" "move container to workspace number 3; workspace number 3")
          (bind "$mod+Shift+4" "Move to ws 4" "move container to workspace number 4; workspace number 4")
          (bind "$mod+Shift+5" "Move to ws 5" "move container to workspace number 5; workspace number 5")
          (bind "$mod+Shift+6" "Move to ws 6" "move container to workspace number 6; workspace number 6")
          (bind "$mod+Shift+7" "Move to ws 7" "move container to workspace number 7; workspace number 7")
          (bind "$mod+Shift+8" "Move to ws 8" "move container to workspace number 8; workspace number 8")
          (bind "$mod+Shift+9" "Move to ws 9" "move container to workspace number 9; workspace number 9")
          (bind "$mod+Shift+0" "Move to ws 10" "move container to workspace number 10; workspace number 10")
          (bind "$mod+Ctrl+1" "Swap ws 1" "workspace swap 1")
          (bind "$mod+Ctrl+2" "Swap ws 2" "workspace swap 2")
          (bind "$mod+Ctrl+3" "Swap ws 3" "workspace swap 3")
          (bind "$mod+Ctrl+4" "Swap ws 4" "workspace swap 4")
          (bind "$mod+Ctrl+5" "Swap ws 5" "workspace swap 5")
          (bind "$mod+Ctrl+6" "Swap ws 6" "workspace swap 6")
          (bind "$mod+Ctrl+7" "Swap ws 7" "workspace swap 7")
          (bind "$mod+Ctrl+8" "Swap ws 8" "workspace swap 8")
          (bind "$mod+Ctrl+9" "Swap ws 9" "workspace swap 9")
          (bind "$mod+Ctrl+0" "Swap ws 10" "workspace swap 10")
          (bind "$mod+Shift+U" "Prev workspace" "workspace prev")
          (bind "$mod+Shift+D" "Next workspace" "workspace next")
          (bind "$mod+U" "Prev ws (output)" "workspace prev_on_output")
          (bind "$mod+Page_Down" "Next ws (output)" "workspace next_on_output")
          )
   (bind "$mod+Shift+button4" "Scale ws down (wheel)" "scale_workspace incr -0.05"
         :flags ["whole-window"]
         :hidden true)
   (bind "$mod+Shift+button5" "Scale ws up (wheel)" "scale_workspace incr 0.05"
         :flags ["whole-window"]
         :hidden true)
   (bind "$mod+button4" "Content zoom out (wheel)" "scale_content incr -0.05"
         :flags ["whole-window"]
         :hidden true)
   (bind "$mod+button5" "Content zoom in (wheel)" "scale_content incr 0.05"
         :flags ["whole-window"]
         :hidden true)
   (bind "$mod+f" "Fullscreen" "fullscreen")
   (bind "$mod+Ctrl+f" "Fullscreen (global)" "fullscreen global")
   (bind "$mod+Alt+f" "App fullscreen" "fullscreen_application toggle")
   (bind "$mod+Ctrl+Alt+f" "App fullscreen reset" "fullscreen_application reset")
   (bind "$mod+y" "Toggle tiling/float" "focus mode_toggle")
   (bind "$mod+Shift+f" "Float window" "floating toggle")
   (bind "$mod+Shift+Ctrl+a" "Sticky window" "sticky toggle")
   (bind "$mod+a" "Pin first" "pin beginning"
         :flags ["no-repeat"])
   (bind "$mod+Shift+a" "Pin last" "pin end"
         :flags ["no-repeat"])
   (bind "$mod+Insert" "Select toggle" "selection toggle"
         :flags ["no-repeat"])
   (bind "$mod+Ctrl+Insert" "Select reset" "selection reset"
         :flags ["no-repeat"])
   (bind "$mod+Shift+Insert" "Select move" "selection move"
         :flags ["no-repeat"])
   (bind "$mod+Ctrl+Shift+Insert" "Select to workspace" "selection workspace"
         :flags ["no-repeat"])
   (bind "$mod+Alt+Insert" "Select to trail" "selection to_trail"
         :flags ["no-repeat"])
   (bind "$mod+Shift+z" "To scratchpad" "move scratchpad")
   (bind "$mod+z" "Show scratchpad" "scratchpad show")
   (bind "$mod+Alt+z" "Jump to scratchpad" "scratchpad jump"
         :flags ["no-repeat"])
   (bind "$mod+Ctrl+z" "Last workspace" "workspace back_and_forth")
   (bind "$mod+s" "Cycle width →" "cycle_size h next")
   (bind "$mod+v" "Cycle height ↓" "cycle_size v next")
   (bind "$mod+t" "Toggle full" "toggle_size this 1.0 1.0")
   (bind "XF86AudioMute" "Mute" "exec pactl set-sink-mute \\@DEFAULT_SINK@ toggle"
         :flags ["locked"]
         :hidden true)
   (bind "XF86AudioLowerVolume" "Vol down" "exec pactl set-sink-volume \\@DEFAULT_SINK@ -5%"
         :flags ["locked"]
         :hidden true)
   (bind "XF86AudioRaiseVolume" "Vol up" "exec pactl set-sink-volume \\@DEFAULT_SINK@ +5%"
         :flags ["locked"]
         :hidden true)
   (bind "XF86AudioMicMute" "Mic mute" "exec pactl set-source-mute \\@DEFAULT_SOURCE@ toggle"
         :flags ["locked"]
         :hidden true)
   (bind "XF86AudioPlay" "Play/pause" "exec playerctl play-pause"
         :flags ["locked"]
         :hidden true)
   (bind "XF86AudioPause" "Play/pause" "exec playerctl play-pause"
         :flags ["locked"]
         :hidden true)
   (bind "XF86AudioPrev" "Prev track" "exec playerctl previous"
         :flags ["locked"]
         :hidden true)
   (bind "XF86AudioNext" "Next track" "exec playerctl next"
         :flags ["locked"]
         :hidden true)
   (bind "XF86AudioStop" "Stop" "exec playerctl stop"
         :flags ["locked"]
         :hidden true)
   (bind "XF86MonBrightnessDown" "Brightness down" "exec brightnessctl set 5%-"
         :flags ["locked"]
         :hidden true)
   (bind "XF86MonBrightnessUp" "Brightness up" "exec brightnessctl set 5%+"
         :flags ["locked"]
         :hidden true)
   (bind "Print" "Screenshot" "exec grim")
   (mode "$mod+F1" "keys")))

(def notify-mode-map
  (mode "$mod+grave" "notify"
        (bind "grave" "Dismiss all" "exec makoctl dismiss -a")
        (bind "d" "Dismiss" "exec makoctl dismiss")
        (bind "r" "Restore" "exec makoctl restore")))

(def resize-mode-map
  (mode "r" "resize" {:exit-on-bind false}
        (bind "h"          "Shrink width"  "resize shrink width 50px")
        (bind "l"         "Grow width"    "resize grow width 50px")
        (bind "k"            "Shrink height" "resize shrink height 50px")
        (bind "j"          "Grow height"   "resize grow height 50px")
        (bind [shift "h"]  "Shrink right"  "resize shrink right 50px")
        (bind [shift "l"] "Grow right"    "resize grow right 50px")
        (bind [shift "k"]    "Shrink down"   "resize shrink down 50px")
        (bind [shift "j"]  "Grow down"     "resize grow down 50px")))

(def layout-mode-map
  (mode "l" "layout"
        (bind "t"              "Toggle h/v"            "set_mode t")
        (bind "y"              "Transpose layout"      "layout_transpose")
        ;; Fit columns (h) — bare
        (bind "f"              "Fit visible (prop)"    "fit_size h visible proportional")
        (bind "e"              "Fit visible (equal)"   "fit_size h visible equal")
        (bind "h"          "Fit ←beg"              "fit_size h tobeg proportional")
        (bind "l"         "Fit →end"              "fit_size h toend proportional")
        (bind "j"          "Fit all"               "fit_size h all proportional")
        (bind "k"            "Fit active"            "fit_size h active proportional")
        ;; Fit rows (v) — shifted
        (bind [shift "f"]      "Fit visible v (prop)"  "fit_size v visible proportional")
        (bind [shift "e"]      "Fit visible v (equal)" "fit_size v visible equal")
        (bind [shift "h"]  "Fit v ←beg"            "fit_size v tobeg proportional")
        (bind [shift "l"] "Fit v →end"            "fit_size v toend proportional")
        (bind [shift "j"]  "Fit v all"             "fit_size v all proportional")
        (bind [shift "k"]    "Fit v active"          "fit_size v active proportional")
        ;; Spawn position
        (bind "a"              "Spawn after"           "set_mode after")
        (bind "i"              "Spawn before"          "set_mode before")
        (bind "0"              "Spawn at start"        "set_mode beg")
        ;; Centering
        (bind "c"              "Center horiz on"       "set_mode center_horiz")
        (bind [shift "c"]      "Center horiz off"      "set_mode nocenter_horiz")))

(def leader-mode-map
  (mode
   [super "Space"] "leader"
   move-mode-map
   zoom-mode-map
   trailmark-mode-map
   layout-mode-map
   resize-mode-map))

(mode [] "default"
      leader-mode-map
      capture-mode-map
      go-mode-map
      power-mode-map
      notify-mode-map
      defaults
      )
