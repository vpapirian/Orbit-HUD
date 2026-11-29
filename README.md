# Orbit HUD

A client-side Fabric mod for Minecraft 1.21.1 with a PvP-style HUD and a Right Shift mod menu, in the spirit of Lunar Client.

## Features

- **Keystrokes**: W/A/S/D, LMB/RMB with live CPS, and the space bar. Labels follow your keybinds; keys fade when pressed.
- **CPS counter**: exact clicks per second, counted from raw mouse input (not tick-limited).
- **FPS, Ping, and Coordinates** (with facing direction).
- **Minimap**: top-down terrain map with vanilla map colors and a rotating player arrow.
- **Mob Health**: health bar for the mob you're looking at, or the last one you hit, with a gradient and absorption.
- **Boss Health**: restyled, movable boss bars. Can hide the vanilla ones.
- **Armor Status** (with colored durability) and **Potion Effects** (with icons and timers).
- **More modules** (off by default, turn them on in the menu): Sprint Status, Speed, Compass, Clock, Day Counter, Biome, Combo, Reach, an Item Counter for arrows, totems, golden apples and pearls, and a **Timer** (stopwatch or countdown) for speedruns and challenges.
- **Zoom** (hold C, scroll to zoom further), **motion blur**, **Fullbright**, and **toggle sprint / sneak** keybinds.
- **Mod menu (Right Shift)**: smooth, rounded UI in the Inter font. Filter mods by category or search, toggle them on their card, and open Options to pick colors on a color wheel (with brightness, opacity and presets), set chroma (rainbow) mode, scale, and per-mod options. Switch between three layout profiles in the sidebar. The **Settings** tab holds the accent color and global options.
- **Layout editor**: drag modules to move them, scroll over one to resize it. Snaps to edges, center and an optional grid (hold Alt to move freely). Arrow keys nudge, Ctrl+Z undoes, R resets.
- Everything is saved to `config/orbithud.json`.

## Build

The mod compiles and runs on **Java 21**. Newer versions crash on launch because this Fabric Loader's Mixin can't read their class files (`Unsupported class file major version 67`). Gradle itself needs some JDK to start (`JAVA_HOME` set, or `java` on your PATH); after that the Gradle toolchain uses JDK 21 for compiling and `runClient`, and downloads it on first run if it's missing.

```bash
./gradlew runClient   # launches a dev Minecraft with the mod
./gradlew build       # jar ends up in build/libs/orbithud-1.1.0.jar
```

On Windows, use `gradlew.bat`. You can also open the folder in IntelliJ IDEA (it imports as a Gradle project).

To play with it, put the jar and [Fabric API](https://modrinth.com/mod/fabric-api) into your `.minecraft/mods` folder, using a Fabric 1.21.1 profile. You can also download a built jar from the repo's **Actions** tab (every push builds one) or from **Releases** (published when a `v*` tag is pushed).

If Gradle can't resolve a version, get the current 1.21.1 values from https://fabricmc.net/develop and update `gradle.properties`.

## Project layout

```
OrbitHud.java            entrypoint: keybinds, HUD render callback, tick, attack hook
Features.java            zoom, fullbright, toggle sprint/sneak, global options
config/HudConfig.java    JSON save/load, layout profiles
hud/HudModule.java       base class: position, scale, colors, chroma, flags
hud/TextModule.java      single-line text modules
hud/ModuleManager.java   module list, render loop, clamping/centering
hud/CpsTracker.java      1-second sliding window of clicks
hud/CombatStats.java     reach and combo tracking
hud/modules/*            each HUD element
gui/ModMenuScreen.java   Right Shift menu (search, cards, color wheel, switches)
gui/HudEditorScreen.java drag/scale layout editor
render/*                 Inter font, anti-aliased shapes, color wheel texture, easing
mixin/*                  mouse input (CPS, zoom scroll), zoom FOV, fullbright, boss bars
```

## Adding a module

Extend `TextModule` (or `HudModule` for custom drawing), call `defineFlag(...)` for any options, and register it in `ModuleManager.init()`. The menu, editor, and config pick it up automatically.
