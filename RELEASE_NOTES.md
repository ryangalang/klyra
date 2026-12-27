# Klyra 1.8-klyra.12

Android build 35

## Bug Fixes & Polish
- **Fixed Queue & Lyrics consistency in Art Mode & Giant Moon Vinyl Mode:** Opening **Queue** or **Lyrics** while in **Art Mode – Orbital Thumb Hub** or **Giant Moon Vinyl Mode** now stays completely inside that mode's own Liquid Glass layout (keeping its own waveform scrubber, elapsed/remaining timestamps, Orbital Hub or Vinyl transport controls, volume control, Shuffle/Repeat/Autoplay pills, and highlighted bottom dock buttons) instead of dropping back to the default Original Klyra UI.
- **Fixed Art Mode full-bleed artwork width:** Replaced `fillMaxSize(0.70f)` with `fillMaxWidth().fillMaxHeight(0.72f)` so the album cover fills edge-to-edge cleanly with no dark gap on the right side.
- **Upgraded truthful `Hi-Res Lossless` / `Lossless` indicator:**
  - Live-subscribes to `NerdStats.current` in both Art Mode and Giant Moon Vinyl Mode so quality badges update immediately when a stream upgrades mid-song.
  - Fixed the `isHiRes` operator-precedence check in Giant Moon Vinyl Mode.
  - Added the interlocking dual sine-wave glyph with smooth shimmer for genuine `Hi-Res Lossless` / `Lossless` streams (never shown for lossy Opus/AAC streams).
- **Original Klyra UI remains completely untouched as the default layout.**
- **Crystal Cassette Mode remains completely removed.**
