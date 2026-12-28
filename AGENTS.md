# Developer Agent Guide: Tethys (ASCII Shark)

This repository contains a Kotlin Multiplatform (KMP) project targeting Android (phone), Compose Desktop, and Wear OS. Follow these critical guidelines to build, compile, and maintain the codebase safely.

---

## 1. Project & Module Architecture
The root Gradle build contains four modules, plus a standalone `legacy/` Android project (not included in root `settings.gradle.kts`):
*   **`:shared`** — KMP library module containing all core entities, MVI logic (`TethysViewModel`, `TethysUiState`), theme elements (`Color`, `Theme`, `Type`), ASCII art, and utilities (`BrailleUtils`).
    *   *Targets:* `androidTarget` + `jvm("desktop")`.
*   **`:composeApp`** — KMP application module providing phone and desktop entry points.
    *   *Targets:* `androidTarget` (produces APK) + `jvm("desktop")` (Desktop JVM app).
    *   *Transitive Dependency Quirk:* Even though `:composeApp` depends on `:shared`, KMP's variant resolution model does **not** transitively expose libraries across multiplatform module boundaries. You **must** duplicate explicit `implementation` declarations (such as Koin and Compose dependencies) in `:composeApp/build.gradle.kts`'s sourceSets so they are visible during compilation.
*   **`:games`** — KMP library module for the aquarium minigames.
    *   *Targets:* `androidTarget` + `jvm("desktop")`; depends on `:shared` (colors, braille art, `mirror`).
    *   Contains `ReefRunGame`, `BubblePopperGame`, `TidalSerpentGame`, `DeepDuelGame`, the `MiniGame` enum, and shared `GameChrome` (48 dp close button + exit confirmation bar).
    *   Same KMP variant rules as `:composeApp`: declare Compose deps in every source set and keep a matching `debugRelease` build type.
*   **`:watchFaceApp`** — Watch Face Format (WFF) watch face, **resource-only** (`android:hasCode="false"`). This is the Wear OS deliverable of the `id.neotica.tethys` Play listing.
    *   *Package:* `id.neotica.tethys`. `minSdk = 36` (WFF v4, Wear OS 6+), `targetSdk = 36`; Play release `versionCode = 8` (local 1.2.2 uses `26`).
    *   No code, no dependencies. Assets are generated PNGs (see `tools/render_shark_frames.py`).
    *   *Play rule:* WFF resources must ship in an AAB **separate** from any Wear app logic bundle — the watch face module must never be merged into another app module.
    *   *Note:* The former `:wearApp` shark activity module was removed; the phone app (`:composeApp`) joins the same listing under the phone form factor later.
*   **`legacy/`** — standalone Tethys Legacy Android app (`id.neotica.tethys.legacy`) for Android 1.5+ (API 3). Java 7, Gradle 3.5 / AGP 2.3.2, compileSdk 24, targetSdk 24, JDK 8; **not** part of the root Gradle build and does not reuse `:shared`, `:games`, Compose, Koin, or AndroidX. See section 8.

---

## 2. Toolchain & Gradle Quirks

*   **AGP 9.2.1 Compatibilities:**
    *   KMP's `kotlin.multiplatform` plugin is incompatible with AGP 9.x's new DSL. You **must** keep `android.newDsl=false` in `gradle.properties`.
    *   `android.builtInKotlin=false` is set globally in `gradle.properties` to prevent conflicts between KMP and AGP's built-in Kotlin support.
*   **WFF Gradle Quirks (`:watchFaceApp`):**
    *   AGP still dexes the generated `R` class even with `hasCode="false"`, and `bundleRelease`/bundletool rejects any dex in a watch face bundle. Keep `isMinifyEnabled = true` for all build types (R8 empties the dex) and `isShrinkResources = false` (the shrinker cannot see WFF-referenced resources).
    *   `minSdk = 36` is required for WFF v4 (Wear OS 6+); versionCode must stay above whatever was last uploaded to the `id.neotica.tethys` listing.

---

## 3. Developer Commands & Verification Steps

*   **Fish Spread Test (headless JVM, no emulator):**
    ```bash
    ./gradlew :shared:desktopTest
    ```
    Runs `FishSpreadTest` (3000 idle ticks) asserting no all-fish cluster and tank coverage. `TethysViewModel` takes an injectable `Random`; the test uses seed 1 so the result is deterministic. Also use for future fish tuning.
*   **Clean Cache:** Clean Gradle configurations and build directories before verifying major structural changes:
    ```bash
    rm -rf build .gradle composeApp/build composeApp/.gradle shared/build shared/.gradle watchFaceApp/build watchFaceApp/.gradle
    ```
*   **Build Desktop Target:**
    ```bash
    ./gradlew composeApp:compileKotlinDesktop
    ```
*   **Build Android Debug Target (Phone):**
    ```bash
    ./gradlew composeApp:compileDebugKotlinAndroid
    ```
*   **Build Phone `debugRelease` APK (minified + shrunk):**
    ```bash
    ./gradlew composeApp:assembleDebugRelease
    ```
*   **Build Phone Release AAB (Play Store):**
    ```bash
    ./gradlew composeApp:bundleRelease
    ```
*   **Build Watch Face (WFF) Debug APK:**
    ```bash
    ./gradlew :watchFaceApp:assembleDebug
    ```
*   **Build Watch Face (WFF) Release AAB (Play Store):**
    ```bash
    ./gradlew :watchFaceApp:bundleRelease
    ```
*   **Regenerate Watch Face Art Assets** (requires Python 3 + `pip install pillow matplotlib`):
    ```bash
    python3 tools/render_shark_frames.py
    ```
*   **Regenerate Live Wallpaper Thumbnail** (same Python deps):
    ```bash
    python3 tools/render_wallpaper_preview.py
    ```
*   **Regenerate README & gallery screenshots** (headless Compose Desktop, no emulator):
    ```bash
    TETHYS_SCREENSHOT_DIR="$PWD/resources/screenshots" ./gradlew :composeApp:desktopTest --tests "id.neotica.tethys.tools.ScreenshotRenderTest" --rerun-tasks
    ```
    `ScreenshotRenderTest` returns immediately unless `TETHYS_SCREENSHOT_DIR` is set. It renders the current `phone/` gallery screenshots (`aquarium-*`, `egg-intact`, `mood-*`, `menu`, `stats`, `lore-*`, `minigames`, `shop`, `settings`, `score-share`) and `desktop/app.png`. README keeps only three highlights (`aquarium-green`, `score-share`, `watchface-active`); the full gallery lives in `SCREENSHOTS.md`. `./tools/capture_screenshots.sh` remains the emulator flow for gameplay/device captures, and watch-face images come from `tools/render_shark_frames.py`. Compose previews for screens, panels, games, and characters live in the `previews/` packages of `:composeApp`, `:games`, and `:shared`.
*   **Build/test Tethys Legacy** (standalone project; JDK 8 required, e.g. `/path/to/jdk8`; scripts live in `legacy/`):
    ```bash
    cd legacy && JAVA_HOME=/path/to/jdk8 ./gradlew test assembleDebug
    cd legacy && JAVA_HOME=/path/to/jdk8 ./gradlew assembleRelease
    ```
    CI: `.github/workflows/legacy.yml`. Do not treat legacy failures as root-build regressions unless the task touches `legacy/`.
*   **Create a Release (GitHub Actions):**
    Push a version tag to trigger the CI/CD pipeline that builds both APKs and publishes a GitHub Release:
    ```bash
    git tag v1.0.0 && git push origin v1.0.0
    ```
    The workflow is defined in `.github/workflows/release.yml`. It builds phone and watch face APKs, uploads them as build artifacts on every push, and creates a GitHub Release with the APKs attached when a tag matching `v*` is pushed.

---

## 4. Compose Compiler & Lambda Gotchas (Kotlin 2.x)

*   **Named Parameter for Cross-Module Themes:**
    In Kotlin 2.x, the Compose compiler plugin does not always infer a trailing lambda across module boundaries as `@Composable () -> Unit` (inferring it as `() -> Unit` instead, which causes a `ComposableFunction0` type mismatch).
    *   *Rule:* Always call `TethysTheme` from a different module using the explicit `content` named parameter:
        ```kotlin
        // WRONG (can fail to compile across module boundaries)
        TethysTheme { TethysScreen() }

        // CORRECT
        TethysTheme(content = { TethysScreen() })
        ```

---

## 5. Aquarium Interactions (Feature Layer)

*   **State** (`TethysUiState`): shark/fish plus `food`, `ripples`, `bubbles`, `plants`, `foodStock` (per-type food inventory), `themeIndex`, `totalFishEaten`, `isDragging`, `hasInteracted`. Each `FishState` carries a `FishSpecies` plus panic/puff/eating/wander timers. Tuning constants live in `TethysConfig`; per-species numbers in `FishSpecies.kt` (`speciesProfile`).
*   **Species:** `MINNOW` (fast, tight schools, 9sp), `TUNA` (fast, effectively solo, 8sp), `PUFFER` (slow, inflates when scared, 9sp), `ANGLER` (slow, solitary, blinking lure, hunts minnows, 10sp). Spawn slots in `fishSpawnSlots` (6/3/2/1). Angler predation removes minnows and triggers a digest cooldown but **does not** increment the player's count. Braille art per species (left-facing) in `ui/screen/characters/FishArt.kt`; right-facing derived with `String.mirror()`. Art strings use the same Braille Patterns grid as the shark.
*   **Simulation** (`TethysViewModel.tick()`): shark chases the nearest food when present; without food or starving prey it steers toward a recent glass-tap point (`curiosityTimer`) or wanders/bobs. Fish wander toward random interior **roam targets** re-picked on arrival/timeout (`roamX/roamY`, 90–240 frames), with velocity damping and soft edge avoidance. **Loose minnow schooling** uses same-species cohesion/alignment only (`schooling = 0.35`, cohesion capped); tuna/puffer/angler are fully independent (`schooling = 0`). **All fish** apply personal-space separation (`(fw+ofw)/2 + 10px`, distance-weighted, random push when coincident) so they cannot stack. Fish flee near the shark (`fleeRadius = max(140, sharkWidth×0.35).coerceAtMost(220)`), skip food/hunting while fleeing, and only the nearest `FOOD_SEEKERS_PER_FOOD = 2` fish seek each food; fish still eat pellets/flakes/krill but ignore shark-only fish foods. Puffers set `puffedTimer` when near the shark or tapped. Food expires; bubbles spawn/rise.
*   **Collision sizes:** fish art is measured once in `TethysScreen` via `TextMeasurer` per species (normal + inflated variants) and pushed to the ViewModel with `setSpeciesSizes`; hitboxes and edge bouncing use those measured sizes (no hardcoded fish width/height).
*   **Input** (unified in `TethysScreen`, not on `Shark`):
    *   One `awaitEachGesture` detector lives on the full-screen clipped reef layer inside `BoxWithConstraints`; bar buttons/menu/panels consume their own taps first. The menu scrim was removed: a tank tap closes an open menu and still acts.
    *   Taps are forgiving: any down not on the shark becomes a tap on release even if the finger moved a little (the old separate tap/drag detectors let a slight movement cancel water taps). Dragging only starts when the down is on the shark and the finger moves past 2× touch slop; the shark drag no longer re-checks the moving hitbox after slop.
    *   The tank is a single screen. `awaitEachGesture` on the full-screen tank layer maps `screenX` directly to `worldX` (no section/camera offset); bar buttons/menu/panels consume their own taps first.
    *   Default tap → `viewModel.tap(worldX, y)` — shark hit = pet, fish hit = scare, otherwise `tapGlass` (larger Canvas splash, fish startle over ~60% of the viewport, short shark curiosity target).
    *   FOOD mode on → every tap calls `viewModel.feedAt(worldX, y, selectedFood)` (consumes 1 of that type, drops it at the tap; skips pet/scare). Empty stock falls back to `tapGlass` and shows `OUT OF <TYPE> — VISIT STORE`.
    *   Drag starting on the shark → `beginDragIfOnShark` / `dragShark` / `endDragShark` (position follows pointer; velocity from drag delta; fatigue distance uses the viewport width)
    *   Theme color is changed from Settings → `COLOR` (no long-press shortcut)
*   **Feedback:** `LocalHapticFeedback` fires when `totalFishEaten` increases; HUD shows `FISH n`; hint hides after first interaction.
*   **Persistence:** `AquariumStore` (common) with `AndroidAquariumStore` (SharedPreferences) and `DesktopAquariumStore` (`~/.tethys/aquarium.properties`). Platform Koin modules (`androidStoreModule`, `desktopStoreModule`) are registered in `TethysApp` / desktop `Main.kt`; `TethysViewModel` receives the store via Koin. Persisted: fish-eaten total, theme, hunger/joy/energy, `bornAtMillis`, `savedAtMillis`, `loreSeen`, `reefBest`, `bubbleBest`, `serpentBest`, `duelBest`, `pearlBest`, `coins`, `foodStock` (per-type counts encoded as `pellets:12,flakes:5,krill:0,minnow:3,tuna:0,puffer:0`), owned store items and equipped decorations/accessories (comma-separated IDs).
*   **Bottom bar & feeding:** a terminal bar above the dirt (hidden in fullscreen/panels/games and before hatch) holds `<FOOD TYPE> ×n | STORE | GAMES | +`. Tapping FOOD opens a second, horizontally scrollable row above the bar with `PELLETS`, `FLAKES`, `KRILL`, `MINNOW`, `TUNA`, and `PUFFER` counts; pellets are selected by default and feeding starts immediately. Tapping another type switches it; tapping FOOD again collapses the row and stops feeding. Each type has its own stack and store bundle: `PELLETS ×5 · 5`, `FLAKES ×5 · 8`, `KRILL ×3 · 9`, `MINNOW ×3 · 6`, `TUNA ×2 · 10`, `PUFFER ×1 · 12`; stock caps at 999 and empties produce an `OUT OF <TYPE>` message. Fish foods are shark-only (`eatenByFish = false`); tank fish ignore them. The `+` opens `AquariumMenu` (Stats / Lore / Minigames / Store / Fullscreen / Settings); STORE opens the store panel and GAMES opens the minigames panel. `MINIGAMES` currently lists `REEF RUN` (flappy-style: tap to swim, gravity, scrolling coral gaps), `BUBBLE POPPER` (45 s timed, Canvas-ring bubbles with combo points and a yellow angler lure that costs 3 s and resets combo; normal bubble radii are 34/40/52 px worth 1/2/3 points, plus the 36 px lure), and `PEARL DIVE` (tap when the sweeping marker is inside the pearl zone; perfect center = +2, 3 lives). `TIDAL SERPENT` (14×22 wrap-around snake, swipe-only steering with a bordered playfield, braille `⣿` body) and `DEEP DUEL` (3-coin entry via the READY `FIGHT` button; three underling waves first — ember jellies cycle normal→warn→red and only edible when not red, spitter jellies fire poison bolts; eating one banks +1 coin and clearing a wave heals +1 heart — then the Angler Queen: 10 HP, a bottom-right virtual joystick drives 2D swimming (the shark rotates to face movement and wraps horizontally across the screen edges), headbutt the weak-point dots around her ASCII to bite, and she grows more aggressive as HP drops; 12-coin win) remain implemented in `:games` with persisted bests but are hidden from the Minigames hub and the SHARK PROFILE share card. All live in `:games`; each has its own frame loop and the aquarium pauses while `activeGame != null` (`MiniGame` enum). Games use the shared `GameChrome` close button (48 dp target) and an exit confirmation bar (`EXIT` / `KEEP PLAYING`) that pauses the game loop. When a run ends, each game shows `RESTART` / `QUIT` buttons (`GameOverActions`); taps elsewhere do nothing (no tap-anywhere restart). Bests (`reefBest`/`bubbleBest`/`serpentBest`) and fastest duel win (`duelBest`) persist; every run banks coins (1 per 2 Reef points, 1 per 3 bubbles, 1 per 2 serpent foods, plus duel fee/bounty). Stats shows lifetime fish eaten, shark age (`bornAtMillis`), level, fish to next level, and coins. Settings uses `AquariumBackup` (`tethys1;f=…;t=…;hu=…;jo=…;en=…;b=…;ls=…;rb=…;bb=…;sb=…;db=…;pb=…;c=…;ow=<owned IDs>;eq=<equipped IDs>;fs=<pellets:12,flakes:5,krill:0,minnow:3,tuna:0,puffer:0>;fd=<pellets legacy>`) with clipboard backup/restore (`LocalClipboardManager`) and Android SAF file export/import (`BackupFileController` via `AndroidPlatformProviders`). Fullscreen uses `LocalFullscreenController` (Android `WindowInsetsControllerCompat`; desktop hides UI only) and the first tap exits.
*   **Levels & lore:** Level derives from lifetime fish eaten via `levelThresholds` in `Lore.kt` (Lv1–15; Lv15 at 120 fish). `LoreEntry` data (six entries) unlocks at Lv 1/3/5/8/12/15; the last body interpolates real stats (`{fish}`). `LorePanel` is a scrollable terminal feed (sealed entries show `[ SEALED — LV n ]`); opening it calls `markLoreSeen()`. `loreSeen` is persisted in progress/backups, and unseen entries render a dot on the `+` segment plus `· NEW` in the menu row.
*   **Egg & birth:** A fresh install (`bornAtMillis == 0` in the store) boots into `EggPhase.INTACT` with environment only (plants/bubbles/dirt, no shark/fish, chrome hidden). Tapping the egg (generous padded hitbox from `setEggSize`) enters `CRACKING` (~35 frames, cracked braille art) and then `completeHatch()` sets `bornAtMillis = now`, spawns the world via `initializeWorld()`, and writes the first save. Nothing is persisted before hatch, so offline decay never applies to an unborn shark. `restoreProgress()` maps a backup with a birth timestamp to `HATCHED`, otherwise back to `INTACT` (world cleared). Egg art/variants live in `ui/screen/characters/Egg.kt`; phases in `EggPhase`.
*   **Shark mind (Tamagotchi):** needs `hunger`/`joy`/`energy` (floors at `NEED_FLOOR`, no death) decay in real time using `nowMillis()` (expect/actual). On launch, elapsed time since `savedAtMillis` is applied as offline decay (capped by `OFFLINE_DECAY_CAP_MS`). `resolveMood()` maps needs to `HAPPY`/`HUNGRY`/`BORED`/`SLEEPY` with enter/exit hysteresis thresholds in `TethysConfig`.
*   **Mood behavior:** bob frequency/amplitude are scaled (sleepy gentlest), chase accel/speed vary by mood, sleepy regenerates energy, and when `HUNGRY` with hunger ≤ `STARVING_HUNGER` the shark actively hunts the nearest fish. Thought bubbles (`ThoughtBubble`) show `z z z`, `?`, `><>`, or `♥` transiently; HUD shows the mood word plus a 5-heart joy row and a dedicated `HUNGER [######----] n` meter (inverse of the internal satiety value; rises as the shark gets hungry).
*   **Petting:** tapping the shark calls `petShark()` (joy/energy gain, pet cooldown, `♥` thought, bite snap) instead of the old bite-only action.
*   **Drag limits:** `endDragShark()` measures hold time (`DRAG_FATIGUE_MS`) and total distance; exceeding either penalizes joy/energy, sets `angerTimer` (~6 s) and forces the `ANGRY` mood (fast, aggressive, `!!` thought). After anger expires, low energy naturally resolves to `SLEEPY` ("tired"). The shark's Y is clamped above the bottom bar/food row (`sharkBottomInsetPx`, 108 dp when the bar is visible) and `tick()` resets non-finite/out-of-world positions to the center, so it cannot disappear under the UI or outside the reef.
*   **Feelings text:** `moodPhrase(mood)` in `MoodText.kt` renders a short line under the HUD mood/hearts (e.g., "snapping at the water").
*   **DI:** `appModule` (`shared/.../di/AppModule.kt`) registers `TethysViewModel` with `single { TethysViewModel(store = get()) }`. `TethysViewModel` takes `(store, random = Random.Default)` for deterministic tests; do **not** use `singleOf(::TethysViewModel)` because Koin would require a `Random` definition and crash on launch (this broke the `1.2.0` release). `AppModuleTest` verifies the module resolves with only an `AquariumStore`.
*   **Live wallpaper:** `TethysWallpaperService` (androidMain) runs its own `TethysViewModel` with a read-only store, ticks at ~30 fps while visible, and Canvas-renders the shared braille art (shark/fish/egg/plants/bubbles/ground) using the persisted theme. It never writes progress. Declared in the manifest with `android.service.wallpaper` metadata (`res/xml/tethys_wallpaper.xml`). Settings → `SET LIVE WALLPAPER` launches the system preview directly via `WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER` (`WallpaperLauncher` in `PlatformControllers.kt`, no-op on desktop) because OEM/API-37 pickers may not list sideloaded live wallpapers. The picker thumbnail is a raster PNG (`res/drawable-nodpi/wallpaper_preview.png`) generated by `tools/render_wallpaper_preview.py`; keep it a plain PNG (adaptive-icon thumbnails are skipped by some pickers).
*   **Single tank & bounds:** the tank is one screen wide. `setBounds(width, waterBottomY, sharkBottomInsetPx)` sets the world width to the viewport, keeps the shark above the bottom bar/food row, and initializes 6 plants/12 fish. The wallpaper calls `setBounds(width, waterBottomY)`.
*   **Screen chrome / ground:** HUD uses `statusBarsPadding()` and shows `EATEN n` (lifetime fish eaten) plus mood word + hearts. The bottom respects `WindowInsets.navigationBars`; a 24dp `DirtSurface` texture sits above the nav inset and the tank's water bounds end at the dirt top — `setBounds(width, waterBottomY, sharkBottomInsetPx)` keeps shark/fish/drag above it, seaweed roots at `bottomY = waterBottomY`, and dropped food is clamped into the water area. `MainActivity` requests `SystemBarStyle.dark` so status/nav icons stay visible on black.
*   **Palette:** `ui/theme/AquariumPalette.kt` (`aquariumColors(index)` + `fishColor(species)`) colors shark/minnow/tuna/puffer/angler/food/bubbles/plants/ground per theme; `aquariumThemeName(index)` labels the Settings color row. Six themes: GREEN/CYAN/AMBER are free; ICE/MAGMA/ABYSS are shop items. `cycleTheme()` only cycles owned themes.
*   **Shop & cosmetics:** `data/Shop.kt` defines the cosmetic catalog (5 tank decorations, a shark crown, 3 premium themes) with coin prices, while `data/Food.kt` defines `FoodKind` (`PELLETS`/`FLAKES`/`KRILL` plus shark-only `MINNOW`/`TUNA`/`PUFFER`) with bundle size, price, satiety, joy, and `eatenByFish`. Owned IDs persist and restore; the STORE panel buys cosmetics plus repeatable per-type food bundles (`buyFood(kind)`); a full pouch returns `PurchaseResult.FULL`. Owned decoration/accessory rows toggle equip/unequip (`toggleEquip`); bought items auto-equip and old saves migrate with all owned decorations/crown equipped. Only equipped decorations render along the water bottom and only the equipped crown renders above the shark. Premium themes are not equip toggles; they stay in the Settings color cycle. Food visuals use each kind's glyph and a theme-safe color; shark gains are summed from the kinds eaten.
*   **Score sharing:** `ScoreShare` (`data/ShareScore.kt`) is the summary model for all five game-over screens and the Stats `SHARK PROFILE` (level, fish eaten, coins, three hub game bests: REEF RUN, BUBBLE POPPER, PEARL DIVE). Tidal Serpent and Deep Duel keep persisted bests but are omitted from `profileShare` and the profile preview. `ScoreShareCard`/`ScoreSharePreview` live in `composeApp/src/commonMain/kotlin/id/neotica/tethys/feature/share/ScoreShareUi.kt`: a 9:16 terminal card in the current `AquariumColors` with `SHARK_NORMAL`, a `TETHYS` header, a footer with an ASCII/block-art Google Play mark (`GET IT ON` / `Google Play`) and `Shared from Tethys`, and no link/handle, captured with `rememberGraphicsLayer`/`toImageBitmap`. The preview shows `SHARE`, `STORY` (only when the sharer reports Instagram), and `CANCEL`; `shareText()` is caption-only plus `Played on Tethys`. `ScoreSharer`/`LocalScoreSharer`/`NoOpScoreSharer` live in `PlatformControllers.kt`; the Android implementation in `AndroidPlatformProviders.kt` writes a 1080×1920 PNG to `cacheDir/share/tethys-score.png` and shares via `${applicationId}.fileprovider` (`FileProvider` + `res/xml/file_paths.xml`, `ClipData` and read grant). `STORY` targets package `com.instagram.android` through the manifest `<queries>` entry and falls back to the system chooser if it cannot open. Each game takes an optional `onShareScore` and `StatsPanel` an optional `onShare`; `TethysScreen` holds `pendingShare` and opens the preview. Desktop defaults to no-op, so share controls are hidden; Android runtime sharing needs device testing. The FileProvider comes from the transitive `androidx.core` supplied by `activity-compose` (do not add `libs.androidx.core.ktx` 1.19.0 here: it requires compileSdk 37 while the app compiles against 36).
*   **Privacy & local data:** no `INTERNET` permission, accounts, ads, analytics, or tracking SDKs. Progress is local only (`AquariumStore`). On-demand features touch external surfaces only when the user acts: clipboard backup/restore, Android SAF export/import via `BackupFileController`, and score sharing via a temporary cache PNG handed to the chosen app through `FileProvider`. `PRIVACY_POLICY.md` documents this (updated 2026-12-20) and must stay in sync with filesystem/clipboard/sharing behavior; the hosted copy is the Play privacy-policy URL.

---

## 6. Watch Face Specifics (Watch Face Format)

*   **Format:** The watch face is a **Watch Face Format v4** document (`:watchFaceApp/src/main/res/raw/watchface.xml`), targeting Wear OS 6+ (API 36+). No Kotlin code — the Wear OS system renders it.
*   **Why WFF:** Wear OS 5+ devices/emulators only list WFF watch faces in the picker. The legacy `androidx.wear.watchface` service approach is deprecated and silently hidden on Wear OS 5. As of Jan 2026 Google requires WFF for watch face installs.
*   **Packaging:** Play requires the WFF watch face AAB to be **separate** from any Wear app logic bundle. The `id.neotica.tethys` listing serves the watch face to Wear devices and (later) the phone app to phones — separate bundles per form factor, same listing.
*   **Manifest:**
    *   `<application android:hasCode="false">`
    *   `<property android:name="com.google.wear.watchface.format.version" android:value="4" />`
    *   `android.hardware.type.watch` uses-feature
*   **Data Sources:** Time `[HOUR_0_23_Z]`/`[MINUTE_Z]`, battery `[BATTERY_PERCENT]`, steps `[STEP_COUNT]` — all system-provided, **no permissions or Health Services needed**.
*   **Swim Animation:** Four pre-rendered PNG frames (green + white ambient variants) toggled by `<Condition>` on `[MILLISECOND]` quarters (250 ms each, 4 fps; play order 1→3→2→4 for a ping-pong swish). Bob is a `<Transform target="y" mode="BY">` triangle-wave expression on `[SECOND_MILLISECOND]` (±4 units).
*   **Bubbles:** Eight pre-rendered bubble layers (green + white ambient) drawn behind the shark, toggled by `<Condition>` on `[SECOND] % 4` / `[MILLISECOND]` (500 ms cadence, 4 s loop). Bubbles are rendered by `tools/render_shark_frames.py` (not expression transforms — data-source transforms are inert on some WFF runtimes).
*   **Dirt:** Static two-row braille ground strip (`dirt.png` / `dirt_ambient.png`, rendered from `DirtSurface.kt` patterns by `tools/render_shark_frames.py`) placed at the bottom, masked into a curved seabed by the round clip.
*   **Ambient Mode:** Duplicate layers with `alpha="0"` + `<Variant mode="AMBIENT" target="alpha" value="255" duration="0">` (green layers hide in ambient, white layers show). Every ambient alpha `<Variant>` must include `duration="0"` to disable the AOD fade transition; without it, Wear OS 6 can leave active layers hidden after ambient (Google issue 452423520). Millisecond expressions stop updating in ambient, freezing the frame.
*   **ASCII Art Rendering:** `SHARK_NORMAL`..`SHARK_NORMAL4` and the `DirtSurface.kt` braille patterns are rendered to PNG by `tools/render_shark_frames.py` using DejaVu Sans (the mono DejaVu variant lacks Braille Patterns; regular DejaVu Sans has them at uniform 1500-unit advance). Ordinary spaces are normalized to U+2800 so the braille grid aligns.
*   **Preview:** `res/xml/watch_face_info.xml` references `@drawable/preview` (450×450 PNG mock with time, shark, bubbles, stats, and dirt rendered by the same script).
*   **Release line:** Phone `1.2.1` is the current stable phone release (local `versionCode = 24`; not yet uploaded to Play). Watch face `1.2.2` (local `versionCode = 26`, WFF v4 / Wear OS 6+) fixes the active-layer ambient bug; Play release is 8 / 1.1.0 (WFF v1, Wear OS 4+), and older devices stay on that release. `1.2.0` was a broken release (Koin DI crash on launch — use `1.2.1`). Use distinct local codes per form factor before uploading to the `id.neotica.tethys` Play listing; local `versionCode` must stay above Play-burned codes (3, 4, and 8 for the watch face).

---

## 7. Release Signing

*   **Keystore:** Create a `keystore.properties` file in the project root (based on `keystore.properties.example`). It is gitignored.
    ```properties
    storeFile=/path/to/your/keystore.jks
    storePassword=your-store-password
    keyAlias=your-key-alias
    keyPassword=your-key-password
    ```
*   **No Keystore Fallback:** When `keystore.properties` is missing (or points to a nonexistent keystore file), the `release` build type falls back to the debug keystore. This is safe for local testing but **never upload a debug-signed AAB to Play Store**.
*   **App Bundles:** Play Store requires App Bundles (`.aab`), not APKs. Build with:
    ```bash
    ./gradlew composeApp:bundleRelease     # Phone
    ./gradlew :watchFaceApp:bundleRelease  # Watch face (Wear form factor)
    ```
*   **CI signing:** GitHub Actions decodes `TETHYS_KEYSTORE_BASE64` (plus `TETHYS_STORE_PASSWORD` / `TETHYS_KEY_ALIAS` / `TETHYS_KEY_PASSWORD` secrets) into a temporary `keystore.properties`, so CI APKs share the Play upload certificate. Debug and `debugRelease` builds use `applicationIdSuffix = ".dev"` so they coexist with Play installs; `release` keeps `id.neotica.tethys`. CI overrides versionCode via `CI_VERSION_CODE` (`100000 + run` for the app, `200000 + run` for the watch face) to stay unique and monotonic across form factors.

---

## 8. Legacy App (Tethys Legacy)

*   **Project:** `legacy/` is a standalone Gradle 3.5 / AGP 2.3.2 Android project (`id.neotica.tethys.legacy`, label `Tethys Legacy`, `minSdkVersion 3`, `compileSdkVersion 24`, `targetSdkVersion 24`, Java 7, JDK 8). Never add it to the root `settings.gradle.kts`; build it with `legacy/gradlew`. Current version `1.2.0` / `versionCode 4`.
*   **Dependencies:** no Compose, Koin, AndroidX, or Kotlin; plain `android.app.Activity`, custom `AquariumView` (Canvas) and Java 7. The only bundled dependency is a DejaVu Sans subset for Braille Patterns (`app/src/main/assets/fonts/DejaVuSans.ttf`, license in `assets/fonts/LICENSE_DEJAVU` and `legacy/THIRD_PARTY_NOTICES`). UI labels use `Typeface.MONOSPACE`; art uses `Typeface.createFromAsset`.
*   **v1.2.0 features:** Canvas aquarium (braille shark + 5 minnows + 1 ambient puffer, plants, bubbles, dirt); tap water to feed a pellet, tap shark to pet, drag shark, tap fish to scare; egg → hatch; hunger/joy real-time decay with capped offline decay; `HAPPY`/`HUNGRY`/`BORED` moods; hungry shark hunts minnows (puffer is ambient/friendly); `SharedPreferences` persistence; three terminal themes (GREEN/CYAN/AMBER); stats, help, reset, `CHECK FOR UPDATES` (HoloMarket), and a `tethys1;…` backup-code bridge with copy/paste; `GAMES` hub (after hatch) with `REEF RUN`, `BUBBLE POPPER`, and `PEARL DIVE` (pure Java logic, Canvas rendering, tap controls, paused aquarium, `EXIT`/`KEEP PLAYING` confirm, `RESTART`/`QUIT` game over) and persisted bests bridged as `rb`/`bb`/`pb`; read-only live wallpaper (API 7+, `SET LIVE WALLPAPER` menu row) sharing `LegacyTankRenderer`/`LegacyPalette` with the main screen. No store/lore/share/FileProvider/Tidal Serpent/Deep Duel.
*   **Source layout:** `legacy/app/src/main/java/id/neotica/tethys/legacy/`: `TethysLegacyActivity`, `AquariumView`, `LegacyGame`, `LegacyReefRun`, `LegacyBubblePopper`, `LegacyPearlDive`, `LegacyPalette`, `LegacyTankRenderer`, `LiveWallpaperLauncher`, `TethysLegacyWallpaperService`, `LegacyRules`, `LegacyState`, `LegacyStore`, `BackupCodec`, `ClipboardHelper`, `HoloMarketLauncher`, generated `Art`. `Art.java` and dirt patterns are generated from the modern Kotlin art by `legacy/tools/generate_art.py`; `legacy/tools/subset_font.py` rebuilds the font subset (requires `fonttools`); `legacy/tools/render_wallpaper_preview.py` writes the unqualified `wallpaper_preview.png`. Unit tests (JUnit 4.12, `testOptions.unitTests.returnDefaultValues = true`) cover rules, gameplay, arcade logic, and backup codec; they run on the JVM with no emulator.
*   **API 3 compatibility rules:** Cupcake resources must have an unqualified `res/drawable/<name>.png` default (density-qualified PNGs are packaged `-v4`; mipmaps/vectors/adaptive icons fail). Launcher is `@drawable/ic_launcher`, never `@mipmap/ic_launcher`. Avoid `View.postInvalidateOnAnimation`, `SharedPreferences.Editor.apply()` (use `commit()`), Java 8+ APIs, and top-level references to API 11 classes. `ClipboardHelper` isolates `android.text.ClipboardManager` (API 3–10) from the API 11+ `ClipboardManager`/`ClipData` path behind a runtime SDK check. `LiveWallpaperLauncher` and `TethysLegacyWallpaperService` isolate API 7+ wallpaper classes; API 3–6 never load them and the menu row is hidden.
*   **HoloMarket update check:** `HoloMarketLauncher` implements the public intent API in `docs/INTENTS.md` using action `id.neotica.holomarket.action.OPEN_MY_APPS` with extra `package = context.getPackageName()` (`id.neotica.tethys.legacy`). It omits `Intent.setPackage` (API 4+, legacy supports API 3), adds `FLAG_ACTIVITY_NEW_TASK` only for non-Activity contexts, and catches `ActivityNotFoundException`; `CHECK FOR UPDATES` closes the menu on success or shows the `holomarket_missing` Toast fallback. No permissions, no result handling.
*   **Backup bridge:** `BackupCodec.encode` emits a modern-compatible `tethys1;f=…;t=…;hu=…;jo=…;en=…;b=…` code with legacy game bests in `rb`/`bb`/`pb` and other modern-only fields zeroed; `decode` accepts modern codes, keeps f/t/hu/jo/en/b and `rb`/`bb`/`pb`, maps premium themes (3–5) to GREEN, and resets unsupported modern data on later export. Legacy stores `energy` only for codec compatibility.
*   **CI:** `.github/workflows/legacy.yml` runs on `main`, PRs, `v*`, and `legacy-v*` tags: JDK 8, cached Android platform 24/build-tools 25.0.0, tests + `assembleRelease`, AAPT Cupcake icon/resource checks (including `wallpaper_preview`), live-wallpaper manifest checks, `targetSdk 24` check, `apksigner verify --min-sdk-version 3`, artifact upload, and on tags attaches `TethysLegacy-v<version>.apk` to the GitHub release (or creates a `legacy-v*` release), optionally submits to HoloMarket at `https://public.neotica.id/publish` with Tethys keystore secrets. Local signing uses `RELEASE_KEYSTORE_PATH`, `RELEASE_KEYSTORE_PASSWORD`, `RELEASE_KEYSTORE_ALIAS`, `RELEASE_KEY_PASSWORD` env vars; falls back to debug signing when absent.
*   **Distribution caveat:** targetSdk 24 is intentional for old devices; modern Android package installers may still reject low-target APKs (and Wear/Play policies do not apply). Treat this as a GitHub/HoloMarket sideload companion, not a Play deliverable. A real API 3 emulator/device is hard to obtain; tests/CI verify Cupcake resources and signing, and logic is covered on JVM. Live wallpaper requires API 7+. Do not use an emulator for verification unless the user explicitly asks.

