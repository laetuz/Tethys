#!/usr/bin/env bash
# Capture phone screenshots from a 1080x2400 Android emulator (legacy device flow).
# Most README/gallery captures are rendered by ScreenshotRenderTest instead.
#
# Requirements:
#   - adb on PATH (or ADB=/path/to/adb)
#   - the debug build installed: ./gradlew :composeApp:assembleDebug
#   - an emulator matching the coordinates below (Tethys_Phone_API_34)
#
# Usage:
#   ./tools/capture_screenshots.sh
#
# The screenshots are written to resources/screenshots/phone/.
# Game navigation/end-state captures are listed at the bottom and may need
# manual timing on a slow emulator.

set -euo pipefail

ADB="${ADB:-adb}"
SERIAL="${SERIAL:-}"
if [[ -n "$SERIAL" ]]; then
  ADB="$ADB -s $SERIAL"
fi

PKG="id.neotica.tethys.dev"
ACTIVITY="$PKG/id.neotica.tethys.MainActivity"
OUT="resources/screenshots/phone"
mkdir -p "$OUT"

seed() {
  local fish="${1:-43}" theme="${2:-0}" hunger="${3:-80}" joy="${4:-80}" energy="${5:-80}"
  local coins="${6:-13}" born="${7:-1}"
  local now
  now=$(( $(date +%s) * 1000 ))
  local born_at=0
  [[ "$born" == "1" ]] && born_at=$(( now - 3600000 ))
  cat > /tmp/tethys-seed.xml <<EOF
<?xml version='1.0' encoding='utf-8' standalone='yes' ?>
<map>
    <int name="total_fish_eaten" value="$fish" />
    <int name="theme_index" value="$theme" />
    <float name="hunger" value="$hunger" />
    <float name="joy" value="$joy" />
    <float name="energy" value="$energy" />
    <long name="born_at_millis" value="$born_at" />
    <long name="saved_at_millis" value="$now" />
    <int name="lore_seen" value="0" />
    <int name="reef_best" value="7" />
    <int name="bubble_best" value="5" />
    <int name="serpent_best" value="6" />
    <int name="duel_best" value="24" />
    <int name="coins" value="$coins" />
</map>
EOF
  $ADB push /tmp/tethys-seed.xml /data/local/tmp/ >/dev/null
  $ADB shell run-as "$PKG" mkdir -p shared_prefs
  $ADB shell run-as "$PKG" cp /data/local/tmp/tethys-seed.xml shared_prefs/tethys_aquarium.xml
}

launch() {
  $ADB shell am force-stop "$PKG"
  $ADB shell am start -n "$ACTIVITY" >/dev/null
  sleep 10
}

shot() {
  $ADB exec-out screencap -p > "$OUT/$1.png"
}

tap() {
  $ADB shell input tap "$1" "$2"
}

# --- Aquarium + themes -------------------------------------------------------
seed 43 0; launch; shot aquarium-green
seed 43 1; launch; shot aquarium-cyan
seed 43 2; launch; shot aquarium-amber

# --- Egg ---------------------------------------------------------------------
seed 43 0 80 80 80 13 0; launch; shot egg-intact
tap 540 2185; sleep 2; shot egg-cracking

# --- Menu + panels -----------------------------------------------------------
# NOTE: 1.2.0-beta.2 moved the + into the bottom nav bar and centered the menu;
# the 964,2167 taps below are stale and need re-checking on the emulator.
seed 43 0; launch
tap 964 2167; sleep 1; shot menu
tap 801 1593; sleep 2; shot stats
tap 870 962; sleep 1
tap 964 2167; sleep 1; tap 801 1815; sleep 2; shot minigames
tap 870 503; sleep 1
tap 964 2167; sleep 1; tap 801 2045; sleep 2; shot settings

# --- Lore (unlocked) ---------------------------------------------------------
seed 120 0; launch
tap 964 2167; sleep 1; tap 801 1704; sleep 2; shot lore-unlocked

# --- Games -------------------------------------------------------------------
# Reef Run: MINIGAMES -> REEF RUN (row center 540,698)
#   ready: shot reef-run-ready
#   tap 540 1600 to swim; capture playing/over
# Bubble Popper: MINIGAMES -> BUBBLE POPPER (540,1023)
# Tidal Serpent: MINIGAMES -> TIDAL SERPENT (540,1348)
# Deep Duel: MINIGAMES -> DEEP DUEL (540,1673); FIGHT button center 540,1400

echo "Captured into $OUT (game states: see comments in this script)."
