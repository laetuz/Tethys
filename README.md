<p align="center">
  <a href="#highlights">Highlights</a> •
  <a href="#features">Features</a> •
  <a href="SCREENSHOTS.md">Screenshots</a> •
  <a href="#tethys-legacy">Legacy</a> •
  <a href="#architecture">Architecture</a> •
  <a href="#building">Building</a> •
  <a href="#tech-stack">Tech Stack</a>
</p>

<h1 align="center">🦈 Tethys — ASCII Shark</h1>

<p align="center">
  <b>Tethys</b> is a cross-platform ASCII shark aquarium built with Kotlin Multiplatform + Compose Multiplatform.
  The shark swims, eats fish, idles across your phone, desktop, and wrist — and can be raised, petted, and taken into mini-games.
</p>

---

## Highlights

<table align="center">
  <tr>
    <td align="center" width="36%">
      <strong>📱 Phone</strong>
      <br><br>
      <img src="resources/screenshots/phone/aquarium-green.png" width="220" alt="Tethys aquarium with a braille shark, fish, and the feeding bar">
      <br>
      <sup>Raise a braille shark in a living aquarium</sup>
    </td>
    <td align="center" width="28%">
      <strong>🃏 Score share</strong>
      <br><br>
      <a href="resources/screenshots/phone/score-share.png">
        <img src="resources/screenshots/phone/score-share.png" width="160" alt="Score share card with ASCII shark, game bests, Google Play mark, and Shared from Tethys">
      </a>
      <br>
      <sup>Share cards with an ASCII Google Play mark</sup>
    </td>
    <td align="center" width="36%">
      <strong>⌚ Wear OS</strong>
      <br><br>
      <img src="resources/screenshots/wear/watchface-active.png" width="175" alt="Tethys watch face showing time, shark, battery, and steps">
      <br>
      <sup>Watch face with time, battery, and steps</sup>
    </td>
  </tr>
</table>

The full gallery — themes, moods, menus, store, minigames, desktop, and the ambient watch face — lives in **[SCREENSHOTS.md](SCREENSHOTS.md)**.

---

## Features

- **Living aquarium** — a braille shark, loosely schooling minnows, independent tuna, puffers, and a rare angler fish swim through rising bubbles and swaying seaweed above a textured dirt floor. Tap the glass, feed with `FOOD`, pet the shark, scare fish, or drag the shark to steer it; taps stay forgiving even with a little finger movement.
- **Sentient shark** — hunger, joy, and energy decay in real time, including offline. Moods (happy / hungry / bored / sleepy / angry) drive behavior, thought bubbles (`><>`, `z z z`, `?`, `♥`, `!!`), and a feelings line. Pet it to cheer it up; dragging it around too long makes it snap.
- **Egg, levels & lore** — a fresh install starts with a shark egg to hatch. Lifetime fish eaten raises levels (Lv1–15) and unlocks six STORY log entries plus a CHARACTER archive starting with `003 · PUNCH`.
- **Store, food & cosmetics** — buy food stacks (pellets, flakes, krill, and shark-only feeder minnow, tuna, and puffer), tank decorations, a shark crown, and premium themes. Equip or unequip owned decorations and the crown directly from the store.
- **Minigames** — **REEF RUN**, **BUBBLE POPPER**, and **PEARL DIVE** share persistent bests and one coin bank. Tidal Serpent and Deep Duel remain in the codebase but are hidden from the hub and shared profile for now.
- **Score sharing** — every game-over screen has `SHARE`, and Stats has `SHARE SCORE`. A 9:16 card in the current theme (ASCII shark, score/best/coins, or the three hub game bests) carries an ASCII Google Play mark and `Shared from Tethys`, then goes to the Android share sheet or Instagram's composer. No links or handles.
- **Watch face, live wallpaper & desktop** — a Watch Face Format v4 wear face (Wear OS 6+) with time, battery, and steps; an Android live wallpaper; and the same Compose UI as a desktop JVM app.
- **Local-first & private** — no accounts, ads, analytics, or network permissions. Progress is saved on-device; backups use the clipboard or Android's file picker, and score sharing only hands content to the app you choose. See [PRIVACY_POLICY.md](PRIVACY_POLICY.md).
- **Bottom bar & persistence** — `FOOD`, `STORE`, `GAMES`, and `+` sit above the dirt; the `+` menu opens Stats, Lore, Minigames, Store, Fullscreen, and Settings. Progress survives relaunches with a `tethys1;…` backup code.

---

## Tethys Legacy (Android 1.5+)

A separate, tiny **Java 7 / API 3** companion for old Android devices lives in [`legacy/`](legacy/README.md). It is a standalone Gradle project (not part of the root build; no Compose, Koin, or AndroidX):

- Canvas aquarium with a braille shark, minnows, an ambient puffer, plants, bubbles, and dirt; feed, pet, drag, and scare interactions.
- Egg → hatch, hunger/joy needs, `HAPPY`/`HUNGRY`/`BORED` moods, and hungry minnow hunting.
- `GREEN`/`CYAN`/`AMBER` themes, stats, help, reset, local persistence, and a `tethys1;…` backup-code bridge with the modern app.
- `GAMES` hub with `REEF RUN`, `BUBBLE POPPER`, and `PEARL DIVE`, plus persisted best scores bridged through the backup code.
- Read-only live wallpaper (API 7+) based on the main tank, with a `SET LIVE WALLPAPER` menu entry.
- `CHECK FOR UPDATES` opens HoloMarket's My Apps page through HoloMarket's public intent API (`docs/INTENTS.md`).
- Bundled DejaVu Sans subset for braille; no permissions, network, or ads.

Build with **JDK 8**: `cd legacy && JAVA_HOME=/path/to/jdk8 ./gradlew test assembleRelease` → `legacy/app/build/outputs/apk/app-release.apk`. CI is `.github/workflows/legacy.yml` (Cupcake resource checks, min-SDK-3 signing, `TethysLegacy-v1.2.0.apk`; GitHub/HoloMarket sideload, not Play — `targetSdk 24` is still intended for old devices).

---

## Architecture

```
Tethys
├── :shared                  # KMP library (androidTarget + jvm)
│   └── commonMain
│       ├── feature/tethys/        # TethysViewModel, TethysUiState, config, moods
│       ├── feature/lore/          # Lore entries, characters
│       ├── data/                  # AquariumStore, AquariumBackup, Shop, Food, ScoreShare
│       ├── ui/screen/characters/  # Shark, Fish, Egg, Seaweed, Bubble, DirtSurface
│       ├── ui/theme/              # TethysTheme, AquariumPalette
│       └── utils/                 # Braille mirroring, time
│
├── :composeApp              # KMP app (Android + Desktop entry points)
│   ├── androidMain/         # MainActivity, TethysApp (Koin), live wallpaper, sharing
│   ├── desktopMain/         # Main.kt (Koin + Compose window)
│   └── commonMain/          # TethysScreen, overlays, share UI, previews
│
├── :games                   # KMP library (androidTarget + jvm)
│   └── commonMain
│       ├── ReefRunGame, BubblePopperGame, TidalSerpentGame, DeepDuelGame, PearlDiveGame
│       ├── GameChrome, MiniGame
│       └── previews/
│
└── :watchFaceApp            # Watch Face Format face (resource-only, no code)
    └── src/main/
        ├── res/raw/watchface.xml  # Declarative scene, data sources, animation
        └── res/drawable-nodpi/    # Pre-rendered braille shark frames + preview
```

**Four modules. One shared core.** All game logic, state management, ASCII art, and theming live in `:shared`; the mini-games live in `:games`; platform modules provide entry points and platform-specific rendering.

---

## Building

```bash
# Phone
./gradlew composeApp:assembleDebug

# Desktop
./gradlew :composeApp:run

# Watch face (APK for sideloading, or AAB for Play)
./gradlew :watchFaceApp:assembleDebug
./gradlew :watchFaceApp:bundleRelease
```

> **Watch face note:** the face is a Watch Face Format v4 document (resource-only, `id.neotica.tethys`) requiring Wear OS 6+ (API 36+); older Wear OS 4/5 devices stay on the prior v1 release. Regenerate its braille frame assets with `python3 tools/render_shark_frames.py` (requires `pip install pillow matplotlib`).

> **Screenshots:** most highlight and gallery images are rendered from the shared Compose UI with a headless desktop test (no emulator):
> ```bash
> TETHYS_SCREENSHOT_DIR="$PWD/resources/screenshots" ./gradlew :composeApp:desktopTest --tests "id.neotica.tethys.tools.ScreenshotRenderTest" --rerun-tasks
> ```
> Watch-face images are generated by `python3 tools/render_shark_frames.py`. The device-capture flow in `tools/capture_screenshots.sh` remains available for gameplay captures.

---

## Tech Stack

| Layer | Choice |
|-------|--------|
| Language | Kotlin 2.4 |
| UI | Compose Multiplatform 1.11.1 |
| DI | Koin 4.2.1 |
| Architecture | MVI (TethysViewModel → TethysUiState → TethysScreen) |
| Games | `:games` KMP library (Compose canvas/text, frame loops) |
| Watch face | Watch Face Format v4 (XML + pre-rendered PNG frames, Wear OS 6+) |
| Build | Gradle + AGP 9.2.1 + KMP plugin |
