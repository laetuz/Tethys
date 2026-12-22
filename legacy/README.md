# Tethys Legacy

A standalone companion app for **Android 1.5 Cupcake (API 3) and later**, in the same spirit as the modern Tethys aquarium but built as a tiny Java 7 / Android Views app with no Compose, Koin, or AndroidX dependencies.

It lives in its own Gradle project under `legacy/` and is **not part of the root build**.

## Features (v1.1.0)

- Canvas-rendered terminal aquarium: braille shark, five minnows, one ambient puffer, plants, bubbles, and dirt.
- Tap water to drop a pellet and feed; tap the shark to pet it; drag the shark to steer it; tap a fish to scare it.
- Hatch the shark from its egg on a fresh install.
- Hunger and joy decay in real time (with capped offline decay); `HAPPY`, `HUNGRY`, and `BORED` moods. Hungry sharks hunt minnows.
- Three terminal themes: `GREEN`, `CYAN`, and `AMBER`.
- Stats panel plus a menu with theme, backup code, help, update check, and reset.
- `GAMES` hub after hatching with `REEF RUN`, `BUBBLE POPPER`, and `PEARL DIVE`; best scores persist locally and bridge through the `tethys1` backup code (`rb`, `bb`, `pb`).
- `CHECK FOR UPDATES` opens HoloMarket's My Apps / app detail page through the public intent API in [`docs/INTENTS.md`](../docs/INTENTS.md); shows a Toast fallback when HoloMarket is not installed.
- `tethys1;…` backup-code bridge with the modern Tethys app (copy/paste through the system clipboard). Legacy fields (including game bests) are preserved; importing a legacy code into the modern app resets unsupported modern fields.
- Locally persisted progress (`SharedPreferences`), no permissions, no network, no ads.

### Deliberately not included

Store and cosmetics, lore/characters, score sharing/file backups, live wallpaper (API 7+), angler/puffer mechanics, modern mood/energy systems, and the hidden Tidal Serpent / Deep Duel games.

## Build

Requires **JDK 8** and Android SDK platform 21 with build-tools 25.0.0.

```bash
cd legacy
JAVA_HOME=/path/to/jdk8 ./gradlew test assembleDebug
JAVA_HOME=/path/to/jdk8 ./gradlew assembleRelease
```

Release APK: `legacy/app/build/outputs/apk/app-release.apk` (debug-signed unless `RELEASE_KEYSTORE_PATH`, `RELEASE_KEYSTORE_PASSWORD`, `RELEASE_KEYSTORE_ALIAS`, and `RELEASE_KEY_PASSWORD` are set).

CI: `.github/workflows/legacy.yml` builds, tests, verifies Cupcake-compatible resources and min-SDK-3 signing, attaches `TethysLegacy-v<version>.apk` to releases, and submits tagged APKs to HoloMarket.

## Android 1.5 notes

- Launcher icon must stay `res/drawable/ic_launcher.png`; no mipmaps, adaptive icons, vectors, or density-qualified-only resources.
- `android.text.ClipboardManager` is used on API 3–10, with an API 11+ implementation isolated behind a runtime SDK check.
- The braille art uses a bundled subset of DejaVu Sans (`src/main/assets/fonts/DejaVuSans.ttf`); see `THIRD_PARTY_NOTICES` and `src/main/assets/fonts/LICENSE_DEJAVU`.
- `targetSdkVersion` is 21 for the legacy build; modern Android package installers (API 34+) reject low-target APKs, so this APK is for older devices and sideload/legacy stores, not Play.
- `legacy/tools/generate_art.py` regenerates `Art.java` from the shared modern art; `legacy/tools/subset_font.py` rebuilds the font subset (requires `fonttools`).
