<p align="center">
  <a href="#-features">Features</a> •
  <a href="#-previews">Previews</a> •
  <a href="#-architecture">Architecture</a> •
  <a href="#-building">Building</a> •
  <a href="#-tech-stack">Tech Stack</a>
</p>

<h1 align="center">🦈 Tethys — ASCII Shark</h1>

<p align="center">
  <b>Tethys</b> is a cross-platform ASCII shark aquarium built with Kotlin Multiplatform + Compose Multiplatform.
  The shark swims, eats fish, and idles across your phone, desktop, and wrist.
</p>

---

## Previews

<table align="center">
  <tr>
    <td align="center" width="33%">
      <strong>📱 Phone</strong>
      <br><br>
      <a href="resources/android_prev_1.mp4">
        <img src="resources/img_2.jpg" width="40%" alt="Phone preview — click for video">
        <br>
        <sup>▶ Click screenshot for video</sup>
      </a>
    </td>
    <td align="center" width="33%">
      <strong>🖥️ Desktop</strong>
      <br><br>
      <img src="resources/img_1.png" width="90%" alt="Desktop preview">
      <br>
      <sup>Desktop shares the same Compose UI</sup>
    </td>
    <td align="center" width="33%">
      <strong>⌚ Wear OS</strong>
      <br><br>
      <a href="resources/wear_prev_1.mp4">
        <img src="resources/img.png" width="70%" alt="Wear OS preview — click for video">
        <br>
        <sup>▶ Click screenshot for video</sup>
      </a>
    </td>
  </tr>
</table>

---

## Features

- **Swimming shark** — gentle sinusoidal bob with two-frame animation creates a fluid swimming illusion
- **Egg birth** — a fresh install starts with a braille shark-egg case; tap it to crack it open and release the shark. That moment is the shark's birth (Stats age counts from hatch), and nothing is saved before it
- **Sentient shark** — hunger, joy, and energy decay in real time (including offline); moods (happy / hungry / bored / sleepy / angry) drive its behavior and thought bubbles. Pet it to cheer it up, feed it to keep it full — a starving shark hunts fish on its own, and dragging it around too long makes it snap.
- **Feelings text** — the HUD shows a short line describing the shark's current mood
- **Live wallpaper** — an Android live wallpaper renders the same aquarium (theme, shark, fish, egg) behind your home screen; set it from Settings → `SET LIVE WALLPAPER`
- **System menu** — a terminal-style FAB (bottom-right) opens stats (lifetime fish eaten, shark age, level), a deep-sea research lore feed that unlocks by level, locked lore slots, immersive fullscreen, and settings with backup/restore via clipboard code or an Android file export/import
- **Levels & lore** — eating fish levels up the shark (Lv1–15); milestone logs (Lv 1/3/5/8/12/15) tell a cold research-log story that ends with the observer being recognized. Unseen entries mark the FAB with a dot until read
- **REEF RUN mini-game** — guide the shark through scrolling coral gaps with taps; your best score is saved
- **Hungry predator** — chase and eat little fish with AABB collision detection; fish respawn at random edges
- **Four species** — schooling minnows, solo tuna, puffers that inflate when startled, and a rare angler fish that lures and hunts minnows (it can be eaten too); fish wander idly, compete with the shark for dropped food, and flee when it approaches
- **Bite mechanics** — the shark opens its mouth when it catches a fish or when you tap it
- **Touch aquarium** — tap the water to drop food (the shark chases it and fish are lured), tap a fish to scare it away, and drag the shark to steer it; green/cyan/amber colors switch from Settings
- **Living tank** — fish flee the shark, school together, and seek nearby food; bubbles rise, seaweed sways from a textured dirt floor, and you can plant more
- **Persistent stats** — fish-eaten count and theme survive relaunches (SharedPreferences on Android, `~/.tethys/aquarium.properties` on desktop)
- **Braille mirroring** — hand-rolled `mirror()` extension swaps Braille dots to flip the shark left/right
- **Watch face** — idle shark with time, battery & steps on Wear OS (Watch Face Format), turns white and freezes in ambient mode
- **Three platforms** — single shared codebase targets Android, Desktop JVM, and Wear OS

## Architecture

```
Tethys
├── :shared                  # KMP library (androidTarget + jvm)
│   └── commonMain
│       ├── feature/tethys/  # TethysViewModel, TethysUiState, TethysScreen
│       ├── ui/screen/characters/  # Shark, LittleFish, BrailleUtils
│       └── ui/theme/        # TethysTheme, Color, Type
│
├── :composeApp              # KMP app (Android + Desktop entry points)
│   ├── androidMain/         # MainActivity, TethysApp (Koin)
│   └── desktopMain/         # Main.kt (Koin + Compose window)
│
└── :watchFaceApp            # Watch Face Format face (resource-only, no code)
    └── src/main/
        ├── res/raw/watchface.xml  # Declarative scene, data sources, animation
        └── res/drawable-nodpi/    # Pre-rendered ASCII shark frames + preview
```

**Three modules. One shared core.** All game logic, state management, ASCII art, and themeing live in `:shared`. Platform modules only provide entry points and platform-specific rendering.

## Building

```bash
# Phone
./gradlew composeApp:assembleDebug

# Desktop
./gradlew composeApp:run

# Watch face (APK for sideloading, or AAB for Play)
./gradlew :watchFaceApp:assembleDebug
./gradlew :watchFaceApp:bundleRelease
```

> **Watch face note:** The face is a Watch Face Format v1 document (resource-only, `id.neotica.tethys`), required for Wear OS 5+ pickers and Play installs. Regenerate its ASCII frame assets with `python3 tools/render_shark_frames.py` (requires `pip install pillow matplotlib`).

## Tech Stack

| Layer | Choice |
|-------|--------|
| Language | Kotlin 2.4 |
| UI | Compose Multiplatform 1.11.1 |
| DI | Koin 4.2.1 |
| Architecture | MVI (TethysViewModel → TethysUiState → TethysScreen) |
| Watch face | Watch Face Format v1 (XML + pre-rendered PNG frames) |
| Build | Gradle + AGP 9.2.1 + KMP plugin |
