# Klyra 1.8-klyra.11

Android build 34

## What's New
- **Exactly Three Now Playing Layouts (Original Klyra UI stays Default):**
  - **Original Klyra UI** — completely untouched default experience.
  - **Art Mode – Orbital Thumb Hub (Optional):** Full-bleed album artwork dissolving into a palette-backed animated ambient gradient, drag handle + `Playing from [Source]`, track title & artist, single-line synchronized lyric preview, interactive waveform progress scrubber, glowing Play/Pause center hub surrounded by a draggable circular rotary volume ring (`%` readout), non-overlapping orbital arc controls (`Favorite`, `Previous`, `Next`, `More`), and Liquid Glass bottom dock (`Lyrics`, `Audio Output Pill`, `Queue`).
  - **Giant Moon Vinyl Mode (Optional):** Oversized left-anchored glossy black vinyl disc extending beyond the left edge with realistic grooves, specular sheen, active album artwork center label, smooth 33⅓ RPM rotation (stops on pause/background/reduced motion), brushed-silver S-shaped tonearm & stylus, compact `33⅓ RPM` Liquid Glass pill, two-line synchronized lyrics (active in warm gold, upcoming muted), truthful measured audio quality badge (`NerdStats`), full-width interactive waveform scrubber, Prev / Play-Pause / Next + horizontal Liquid Glass volume slider, and bottom dock.
- **Swipeable Layout Picker (`LayoutPickerSheet`):** Accessible from the Now Playing **Three-Dot menu → Now Playing Layout** and *Settings → Appearance → Now Playing layout*, featuring live mini-previews of all three layouts, a segmented selector, and `Cancel` / `Apply` confirmation (layout only changes after confirmation).
- **Reusable Liquid Glass & Ambient System:** Added `LiquidGlassModifier` (Haze-compatible `26.dp` blur, smoked-crystal fill, diagonal gradient border, ambient shadow) and `AmbientArtworkBackground` (AndroidX Palette-backed smooth animated gradients).
- **Crystal Cassette Mode Removed:** Completely removed cassette UI, components, and enum entry; older saved preferences safely migrate (`VINYL_TURNTABLE` → Giant Moon Vinyl Mode, `CASSETTE_PLAYER` → Original Klyra UI).

## Notes
- Android APKs only in this release (`1.8-klyra.11` / build 34). Windows desktop remains on `1.8.35`.
- Liquid Glass / Original Klyra UI remains the default after updating.
