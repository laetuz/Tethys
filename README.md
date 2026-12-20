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
  The shark swims, eats fish, idles across your phone, desktop, and wrist — and can be raised, petted, and taken into mini-games.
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

Screenshots live in [`resources/screenshots/`](resources/screenshots) and are captured from the phone emulator (540×1200), watch face (450×450), and desktop (790×597).

| Preview | Feature |
|---------|---------|
| <img src="resources/screenshots/phone/aquarium-green.png" width="220" alt="Living aquarium"> | **Living aquarium** — a braille shark, loosely schooling minnows, independent tuna, puffers, and a rare angler fish swim through rising bubbles and swaying seaweed above a textured dirt floor (fish roam their own targets, keep personal space, and never pile into one point). Tap the glass to get the shark's attention, tap a fish to scare it, and drag the shark to steer it; water taps stay responsive even with a little finger movement. |
| <img src="resources/screenshots/phone/aquarium-cyan.png" width="100" alt="Cyan theme"> <img src="resources/screenshots/phone/aquarium-amber.png" width="100" alt="Amber theme"> <img src="resources/screenshots/phone/aquarium-ice.png" width="100" alt="Ice theme"> | **Six themes** — green, cyan, and amber are free; ice, magma, and abyss are bought in the shop and added to the Settings → `COLOR` cycle. |
| <img src="resources/screenshots/phone/egg-intact.png" width="140" alt="Egg intact"> <img src="resources/screenshots/phone/egg-cracking.png" width="140" alt="Egg cracking"> | **Egg birth** — a fresh install starts with a braille shark-egg case. Tap it to crack it open; that moment becomes the shark's birth (Stats age counts from hatch), and nothing is saved before it. |
| <img src="resources/screenshots/phone/mood-hungry.png" width="100" alt="Hungry mood"> <img src="resources/screenshots/phone/mood-sleepy.png" width="100" alt="Sleepy mood"> <img src="resources/screenshots/phone/mood-bored.png" width="100" alt="Bored mood"> | **Sentient shark** — hunger, joy, and energy decay in real time (including offline). A dedicated `HUNGER` meter sits above the mood line alongside the joy hearts. Moods (happy / hungry / bored / sleepy / angry) drive behavior, thought bubbles (`><>`, `z z z`, `?`, `♥`, `!!`), and a feelings line. Pet it to cheer it up; dragging it around too long makes it snap. |
| <img src="resources/screenshots/phone/stats.png" width="220" alt="Stats panel"> | **Stats & levels** — lifetime fish eaten, shark age, level, coins, and progress to the next level (Lv1–15). |
| <img src="resources/screenshots/phone/lore-unlocked.png" width="140" alt="Lore unlocked"> <img src="resources/screenshots/phone/lore-sealed.png" width="140" alt="Lore sealed"> | **Levels & lore** — the LORE panel has STORY (six research-log entries unlocking at Lv 1/3/5/8/12/15) and CHARACTER (a random character archive). The first archived character is `003 · PUNCH`, whose ASCII poses shuffle randomly. Unseen entries mark the `+` with a dot. |
| <img src="resources/screenshots/phone/menu.png" width="220" alt="System menu"> | **System menu** — the `+` in the bottom bar opens Stats, Lore, Minigames, Store, Fullscreen, and Settings. |
| <img src="resources/screenshots/phone/minigames.png" width="220" alt="Minigames hub"> | **Minigames hub** — currently lists Reef Run, Bubble Popper, and Pearl Dive with persistent bests and a shared coin bank (Tidal Serpent and Deep Duel are hidden from the hub for now). |
| <img src="resources/screenshots/phone/reef-run-playing.png" width="140" alt="Reef Run playing"> <img src="resources/screenshots/phone/reef-run-over.png" width="140" alt="Reef Run game over"> | **REEF RUN** — a flappy-style shark swims through scrolling coral gaps; tap to flap, score per gap, and chase your saved best. |
| <img src="resources/screenshots/phone/bubble-popper-playing.png" width="220" alt="Bubble Popper"> | **BUBBLE POPPER** — 45 seconds of rising Canvas bubbles, combo multipliers, and a yellow angler lure that costs 3 seconds and resets your combo. |
| <img src="resources/screenshots/phone/tidal-serpent-playing.png" width="220" alt="Tidal Serpent"> | **TIDAL SERPENT** (currently hidden from the hub) — a 14×22 wrap-around snake; swipe to steer, eat, grow, and avoid biting yourself. |
| <img src="resources/screenshots/phone/pearl-dive-ready.png" width="100" alt="Pearl Dive ready"> <img src="resources/screenshots/phone/pearl-dive-playing.png" width="100" alt="Pearl Dive playing"> <img src="resources/screenshots/phone/pearl-dive-over.png" width="100" alt="Pearl Dive run over"> | **PEARL DIVE** — tap when the sweeping marker enters the pearl zone; perfect center hits score +2, misses cost one of three lives, and the zone narrows as the pace ramps up. |
| <img src="resources/screenshots/phone/deep-duel-waves.png" width="100" alt="Deep Duel waves"> <img src="resources/screenshots/phone/deep-duel-boss.png" width="100" alt="Deep Duel boss"> <img src="resources/screenshots/phone/deep-duel-defeated.png" width="100" alt="Deep Duel defeated"> | **DEEP DUEL** (currently hidden from the hub) — three underling waves (ember jellies cycle normal→red; spitter jellies fire poison bolts) before the Angler Queen. A bottom-right joystick drives 2D swimming; headbutt the weak-point dots around her ASCII to bite. She has 10 HP and grows more aggressive as HP drops. Eating underlings banks coins; clearing waves heals. |
| <img src="resources/screenshots/phone/settings.png" width="220" alt="Settings panel"> | **Settings & backup** — color themes, live wallpaper launch, clipboard backup/restore, and Android file export/import. |
| <img src="resources/screenshots/phone/shop.png" width="140" alt="Shop panel"> <img src="resources/screenshots/phone/aquarium-cosmetics.png" width="140" alt="Tank with cosmetics"> | **Store & cosmetics** — buy food stacks (pellets, flakes, krill, and feeder minnow/tuna/puffer), tank decorations (shell, rock, coral, urchin, starfish), a shark crown, and premium ice/magma/abyss themes. Owned decorations/crown toggle equipment right from the store; the equipped set survives relaunches. |
| — | **Score sharing** — every game-over screen has `SHARE`, and Stats has `SHARE SCORE`. A 9:16 preview card in the current theme (ASCII shark, score, best, coins, or the five game bests) ends with an ASCII Google Play mark and `Shared from Tethys`, and can go to the Android share sheet or straight to Instagram's composer when Instagram is installed; no links or handles. |
| <img src="resources/screenshots/phone/fullscreen.png" width="220" alt="Fullscreen"> | **Fullscreen** — immersive mode hides the HUD and menu; the first tap exits (the screenshot shows the one-time system hint). |
| <img src="resources/screenshots/phone/live-wallpaper.png" width="220" alt="Live wallpaper"> | **Live wallpaper** — an Android live wallpaper renders the same aquarium behind your home screen; set it from Settings → `SET LIVE WALLPAPER`. |
| <img src="resources/screenshots/wear/watchface-active.png" width="180" alt="Watch face active"> <img src="resources/screenshots/wear/watchface-ambient.png" width="180" alt="Watch face ambient"> | **Watch face** — a Watch Face Format v1 face with time, battery, and steps; the shark swims with four frames and bubbles, then turns white and freezes in ambient mode. |
| <img src="resources/screenshots/desktop/app.png" width="220" alt="Desktop app"> | **Desktop** — the same Compose UI runs on the JVM with a persistent `~/.tethys/aquarium.properties` store. |
| — | **Bottom bar & feeding** — the nav bar holds `FOOD`, `STORE`, `GAMES`, and `+`. Tap `FOOD` to open a horizontally scrollable second row with pellets, flakes, krill, and feeder minnow/tuna/puffer (pellets default); tap a type to feed one at a time. Each type has its own stack, bought in the store, and an empty type shows an `OUT OF …` warning. Fish foods are shark-only. |
| — | **Braille mirroring** — a hand-rolled `mirror()` extension swaps braille dots to flip the shark and fish left/right. |
| — | **Persistence** — fish eaten, theme, needs, birth time, lore, game bests, coins, per-type food stocks, owned store items, and equipped decorations/crown survive relaunches (SharedPreferences on Android, properties on desktop), with a `tethys1;…` backup code. |

---

## Architecture

```
Tethys
├── :shared                  # KMP library (androidTarget + jvm)
│   └── commonMain
│       ├── feature/tethys/        # TethysViewModel, TethysUiState, Lore, MoodText
│       ├── data/                  # AquariumStore, AquariumBackup
│       ├── ui/screen/characters/  # Shark, Fish, Egg, Seaweed, Bubble, DirtSurface
│       ├── ui/theme/              # TethysTheme, AquariumPalette
│       └── utils/                 # Braille mirroring, time
│
├── :composeApp              # KMP app (Android + Desktop entry points)
│   ├── androidMain/         # MainActivity, TethysApp (Koin), live wallpaper
│   ├── desktopMain/         # Main.kt (Koin + Compose window)
│   └── commonMain/          # TethysScreen, overlays, previews
│
├── :games                   # KMP library (androidTarget + jvm)
│   └── commonMain
│       ├── ReefRunGame, BubblePopperGame, TidalSerpentGame, DeepDuelGame
│       ├── GameChrome, MiniGame
│       └── previews/
│
└── :watchFaceApp            # Watch Face Format face (resource-only, no code)
    └── src/main/
        ├── res/raw/watchface.xml  # Declarative scene, data sources, animation
        └── res/drawable-nodpi/    # Pre-rendered braille shark frames + preview
```

**Four modules. One shared core.** All game logic, state management, ASCII art, and themeing live in `:shared`; the mini-games live in `:games`; platform modules provide entry points and platform-specific rendering.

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

> **Watch face note:** the face is a Watch Face Format v1 document (resource-only, `id.neotica.tethys`), required for Wear OS 5+ pickers and Play installs. Regenerate its braille frame assets with `python3 tools/render_shark_frames.py` (requires `pip install pillow matplotlib`).

> **Screenshots:** the README images are captured from a 1080×2400 emulator and resized into `resources/screenshots/phone/`. See `tools/capture_screenshots.sh` for the adb seeding/navigation flow; the watch-face previews are generated by `tools/render_shark_frames.py`.

---

## Tech Stack

| Layer | Choice |
|-------|--------|
| Language | Kotlin 2.4 |
| UI | Compose Multiplatform 1.11.1 |
| DI | Koin 4.2.1 |
| Architecture | MVI (TethysViewModel → TethysUiState → TethysScreen) |
| Games | `:games` KMP library (Compose canvas/text, frame loops) |
| Watch face | Watch Face Format v1 (XML + pre-rendered PNG frames) |
| Build | Gradle + AGP 9.2.1 + KMP plugin |
