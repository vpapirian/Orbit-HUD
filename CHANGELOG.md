# Changelog

## 1.1.0

### New look
- Redesigned mod menu: Mods and Settings tabs, a profile sidebar, colored category filters
  (All, New, Info, Combat, World), search, and a grid of mod cards with icons, an Options bar
  and an Enabled/Disabled strip. Options opens the mod's settings in place.
- Smooth, anti-aliased drawing everywhere: rounded panels, soft shadow, open and page
  animations, animated switches, hover effects and smooth scrolling.
- New Orbit logo in the menu header.
- New font: the menu, editor and (optionally) the HUD use Inter instead of the Minecraft font.
- Color wheel picker: hue/saturation wheel, brightness and opacity bars, hex readout and
  one-click preset swatches. Replaces the RGBA sliders.
- HUD boxes and bars have rounded corners (toggle in the Settings tab).
- Keystrokes fade in and out when pressed.

### New modules (off by default)
- Sprint Status, Speed, Compass, Clock, Day Counter, Biome, Combo, Reach, Item Counter
  (arrows, totems, golden apples, ender pearls).
- Timer for speedruns and challenges: stopwatch or countdown, milliseconds, auto start when you
  first move, sound when a countdown ends. Start/Pause and Reset keybinds plus buttons in the menu.

### Features
- Motion blur with a strength slider (Settings tab). Blurs the world only; the HUD stays sharp.
- Zoom (hold C, scroll to change zoom level).
- Fullbright (Settings tab or keybind). Doesn't touch your saved gamma.
- Toggle sprint and toggle sneak keybinds (unbound by default; set them in Controls).
- Hide the HUD while the F3 screen is open.

### Menu and editor
- Search box: start typing in the menu to filter modules.
- Reset button for a single module.
- Three layout profiles you can switch between.
- Settings panel scrolls, so modules with many options fit.
- Layout editor: optional grid snapping, hold Alt to move freely, arrow keys to nudge
  (Shift for 10px), Ctrl+Z to undo, R to reset the selected module.

### Project
- GitHub Actions builds the jar on every push; tagging `v*` publishes a release.
- Added LICENSE (MIT) and this changelog.

## 1.0.0
- First release.
