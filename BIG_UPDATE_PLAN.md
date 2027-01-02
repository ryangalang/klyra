# Klyra 2.0 — Big Update Plan (Roadmap)

> Status: **Ready / Planning locked** — no code changes yet.
> Target release: **Klyra 2.0** — tag as **`v2.0-klyra.1`** (`versionCode = 37+`, Windows `2.0.37`) so existing `1.8-klyra.13` installs still match `KlyraReleases.parse`'s `[0-9]+\.[0-9]+-klyra\.[0-9]+` regex and receive the **in-app update** automatically!
> Target repo: `klyra-foundation` (current shipped version: `1.8-klyra.13` / Android build 36 / Windows `1.8.36`).

---

## 1. Real Music Video Mode (Android & Windows)
**Goal:** Watch the official YouTube music video directly inside Klyra instead of audio-only version swaps.

- Toggle directly in **Now Playing** (`Audio` / `Video`) alongside the existing `Convert to video` audio swap.
- Smooth video surface inside the Now Playing artwork frame with fullscreen landscape support.
- **Picture-in-Picture (PiP) / mini video** support when leaving the app or browsing inside Klyra.
- **Auto-switch back to audio** cleanly when backgrounded or screen is locked (so playback stays uninterrupted and battery-friendly).
- Preserve synced lyrics access and all existing playback controls (play/pause, seek, queue, favorite, volume).
- Fallback gracefully to audio-only mode if no official MV stream is available.

---

## 2. Shareable Song / Lyric Card (Android & Windows)
**Goal:** Turn any favorite lyric line or song into an aesthetic card ready for IG Story, TikTok, or Messenger.

- Tap/long-press one or more lyric lines (or choose **"Share card"** from the song 3-dot menu).
- Auto-generated vertical/square poster card with:
  - Album artwork + smooth color-matched gradient backdrop
  - Clean lyric quote typography, track title, and artist
  - Subtle **Klyra** watermark/logo
- Theme & aspect ratio presets (Dark, Light, Blurred Art, Minimal; `9:16` Story & `1:1` Square).
- One-tap **Save to Gallery / Copy Image / System Share Sheet**.

---

## 3. AutoMix 2.0 (Apple Music / Spotify-Grade DJ Mixing)
**Foundation already in place:** `CrossfadeController.kt`, `TransitionFilterProcessor.kt`, `DesktopAudioEngine`, dual-player equal-power crossfade, beatmatching/tempo stretch, phase lock, 24 dB/oct Butterworth low-pass/high-pass filters, bass swap, echo-out tail, and ONNX track analysis.

### Upgrades to Build
1. **Vocal-safe blending (Stem-aware / Phrase-locked)**
   - Use downbeat + lyric/vocal-end detection so outgoing vocals fade cleanly *before* the incoming song's vocals begin.
   - Add targeted vocal ducking / mid-band EQ dip on the outgoing track when overlapping a vocal intro.
2. **Real-time Key / Harmonic Matching (Camelot Wheel)**
   - Pair compatible BPM + musical key (`8A → 8A / 9A / 7A`, etc.).
   - Optional smart reordering for **Autoplay / Queue** so consecutive tracks flow harmonically.
3. **Zero-latency filter / buffer sync (Android audio pipeline)**
   - Tighten sink `leadUs` compensation in `TransitionFilterProcessor.kt` + beat-accurate scheduling so bass swaps, filter sweeps, and echo-outs hit **on the exact kick drum** instead of seconds ahead/behind.
4. **Adaptive transition style per song pair (Smart DJ Picker)**
   - **Same BPM + High Energy:** 8–16 bar beatmatch + bass swap + filter sweep
   - **Different BPM / Ballad:** reverb / echo-out tail → clean downbeat drop
   - **Live / Spoken outro:** gapless or short ~1.5s fade so endings aren't cut off
5. **Visual "AutoMix Live" indicator + On-demand ONNX**
   - Subtle live pill on Now Playing during transitions (e.g., `Mixing · 118 → 120 BPM · Bass Swap`).
   - Transition style selector & preview: `Smooth`, `Club/DJ`, `Quick Cut`, `Echo Out`.
   - Move **ONNX runtime/models to on-demand download** (enabled only when user turns on AutoMix) to shrink the Android APK size dramatically.
6. **Smart pre-analysis cache**
   - Analyze the next **2–3 queued tracks** in the background while the current track plays and persist BPM/key/phrase/energy metadata locally for zero-delay transitions even when skipping or on slow connections.

---

## 4. Fix Art Mode & Giant Moon Vinyl Mode in Landscape (Android & Windows)
**Confirmed bug (`NowPlayingScreen.kt`):**
- `landscapePlayerAvailable(windowWidth, windowHeight)` (line `1599`) routes directly to `LandscapePlayerLayout(...)` (line `1787`) **before** checking `nowPlayingStyle` (line `2052`).
- Result: rotating an Android phone to landscape, using a tablet, or opening Now Playing on Windows desktop (which is always landscape) ignores **Art Mode** and **Giant Moon Vinyl Mode** and snaps back to the default layout.

### Fix Plan
- Create dedicated responsive **two-column / wide-screen layouts** for both modes so they feel intentional on landscape Android phones, tablets, and Windows desktop (not stretched portrait):
  - **Art Mode (Landscape):** Full-bleed artwork with smooth side/bottom ambient dissolve, crisp track info + waveform scrubber on the left/lower-left, ergonomic Orbital Thumb Hub + rotary volume ring anchored cleanly on the right, plus inline **Lyrics / Queue** switching in-mode.
  - **Giant Moon Vinyl Mode (Landscape):** Oversized spinning vinyl record + brushed-silver tonearm on the left column, synced lyrics + track info + truthful quality badge + waveform scrubber + transport + volume on the right column, plus seamless **Lyrics / Queue** panel switching inside Vinyl Mode.
- Keep **Original Klyra UI (`LandscapePlayerLayout`)** completely unchanged as the default layout when `nowPlayingStyle == LIQUID_GLASS`.
- Also ensure switching modes on Windows updates immediately and persists across restarts without dropping playback.

---

## 5. Audio Fidelity Score & Bit-Perfect Guide (Android & Windows)
**Foundation already in place:** Live **Audio Pipeline** readout (`pipeline_*` — Track Info, Source, Format, Bit Depth, Sample Rate, Bitrate, PCM Data Rate, Decoder, Resampler, DSP/EQ, Loudness, Output Device, Output API, `Bit-exact` status), **Prefer USB DAC**, and **Output precision**.

### Upgrades to Build
1. **Live Audio Fidelity Score Ring (`0–100`)**
   - Computed strictly from the actual live signal path (never faked), with color-coded tiers:
     - **Green `100` — Bit-Perfect:** Mixer-free path at exact sample rate & bit depth with DSP bypassed (Direct USB / Native DSD / Direct PCM / AAudio Exclusive).
     - **Blue `100` — Direct Output / Original Quality:** Untouched audio at original rate & depth with effects off (e.g., host-paced UAC 1.0 DAC / wired Hi-Res).
     - **White `100` — Original Quality:** Standard output at matched format (e.g., 16-bit / 48 kHz) with effects off.
     - **Purple (e.g. `88`) — Bluetooth Lossy Re-encode (`-12`):** LDAC / aptX / AAC / SBC wireless re-encoding.
     - **Amber (e.g. `92`) — Modified / Converted:** Shows exact transparent deductions (`Bit-depth reduced -12`, `Resampled -8`, `EQ / DSP -8`, `USB SW Vol -4`).
2. **Klyra Audio Fidelity Guide Sheet**
   - Accessible straight from **Audio Pipeline** / Now Playing quality badge and **Settings → Playback / Audio**.
   - Explains every ring color, badge, deduction, and live status in plain language.
3. **Bit-Perfect On/Off Explainer Cards + Toggle Safety**
   - Clean guidance cards inside **Audio Output / USB DAC settings**:
     - *Use Bit-Perfect (ON) When...* (USB DAC / Hi-Res DAP, lossless Hi-Res / DSD, no EQ/AutoMix needed)
     - *Turn Bit-Perfect OFF (Daily Listening) When...* (multitasking, screen-lock stutters, EQ/Spatial/ReplayGain/AutoMix active)
     - *Why Bit-Perfect Can Stutter or Pause* (exclusive real-time DAC timing, power saving, audio focus handoffs)

---

## 6. Organized Settings UI Redesign (Android & Windows)
**Current state:** Many flat settings groups (`SettingsSheet.kt` on Android, ~17 `SettingsGroup(...)` sections in `DesktopApp.kt` on Windows) make Settings feel long and cluttered.

### Redesign Plan
- Clean **top-level category hub** (with **Search settings** at top) leading into focused sub-pages — zero lost settings, just dramatically cleaner hierarchy:
  1. **Audio & Playback** — Quality, AutoMix 2.0, Crossfade, ReplayGain/Loudness, Equalizer & AutoEQ, Audio Output / USB DAC, **Bit-Perfect Guide & Audio Fidelity**, Speed, Sleep Timer.
  2. **Appearance & Layout** — Theme (Dark / Light / OLED), Accent Color, **Now Playing Layout** (`Original`, `Art Mode`, `Giant Moon Vinyl`), Liquid Glass / Blur & Reduced Motion, Home Shelves, Canvas toggle.
  3. **Lyrics** — Synced Lyrics, Translation & Romanization, Font/Blur style, Lyrics Sources order, Manual offset.
  4. **Library & Downloads** — Local Music folders, Wi-Fi-only downloads, Keep Liked Songs Downloaded, Storage cap & cleanup, Smart Cache.
  5. **Sources & Addons** — YouTube Music, Addon servers (drag to reorder), WebDAV / SMB, Music Video fallback preference.
  6. **Account & Integrations** — Klyra Cloud / Supabase sync, Last.fm, ListenBrainz, Discord Rich Presence (opt-in), Listen Together.
  7. **System & About** — Language, Diagnostics & redacted Error Log, Privacy/Permissions, **Check for updates** & version card, Open-source licenses.
- Show **live summary values** on every row (e.g., `Lossless`, `Vinyl`, `AutoMix: Smart DJ`, `Bit-Perfect: Off`, `Up to date`) so users can scan state without opening each page.
- Consistent card grouping, icon pills, spacing, and typography — preserving **Liquid Glass** on Android and the **matte dark** shell on Windows.

---

## 7. Windows Desktop UI & Features Upgrade (Dual Reference: `BitChord-Desktop-Revived` + `BitChord-PC`)
**Reference repos (both GPL-3.0, strictly rebranded to Klyra):**
1. **Primary code & layout reference — `https://github.com/Bntagaaa/BitChord-Desktop-Revived`** (branch `1.11.1`, **Kotlin + Compose Multiplatform** — same stack as `klyra-foundation`: `desktopApp`, `desktopHaze`, `desktopUi`, `shared`, `sharedUi`).
2. **UI & Windows-polish reference — `https://github.com/TeamBitChord/BitChord-PC`** (branch `main`, **TypeScript** — *visual/UX reference only*; keep Klyra on our lighter, shared Compose Multiplatform stack instead of Electron).

### What to Adopt for Klyra Windows
1. **Desktop UI & Visual Craft**
   - **Decision for Klyra 2.0:** Use **`BitChord-Desktop-Revived`'s refined Liquid Glass UI** directly as the **DEFAULT Windows UI** (strictly rebranded to **Klyra** with GPL-3.0 attribution). Keep the matte dark shell optional or retired if unneeded.
   - Translucent `desktopHaze` backdrop shaders, Minimal Glass modals, frosted floating top bar, ambient edge-glow sidebar, and Windows Mica tinting.
   - **Artist-tinted pages, Apple TV-style artist backdrops, and artist signatures** (from both `Revived` & `BitChord-PC`).
   - **System Accent & Adaptive Colors** + animated collection backdrop washes, plus **Light & Dark themes** (dark default, plus AMOLED option for OLED screens).
   - **Classic & Centered Fullscreen Player layouts** with interactive previews — plus our fixed **Art Mode** and **Giant Moon Vinyl Mode** in landscape.
   - **Floating Mini-Player** (compact always-on-top bar with live scrubber, lyrics, queue, and video preview).
2. **Windows OS Polish (from `BitChord-PC` & `Revived`)**
   - **System tray popup mini-player** right from the Windows notification area.
   - **Windows taskbar thumbnail toolbar controls** (`play`, `pause`, `skip`, `shuffle`, `repeat`).
   - **Smart memory release while minimized** for lighter RAM footprint.
   - **Keyboard shortcut overlay (`Ctrl+/`)** & refined `Ctrl+K` quick search.
3. **High-Value Desktop Features to Bring Over**
   - **Music Videos + Unified Video Engine + Picture-in-Picture (PiP)** (connects directly with Section 1 — Real Music Video Mode!).
   - **WASAPI Exclusive / ASIO / DSP bypass / 100% volume lock** on Windows (connects directly with Section 5 — Bit-Perfect Audio!).
   - **Best Part** button (jump directly to the most replayed part of a song).
   - **Enhanced Synced Lyrics** (word-level cascade, held-note bloom, gap dot pulse, per-song offset).
   - **10x Faster Downloads** (OkHttp bounded-range engine with offline artwork caching & embedded tags).
   - **Optional future bonus:** Karaoke vocal slider / 4-Stem Karaoke Mode & **Klyra Connect** (phone ↔ PC playback handoff).
4. **Branding & License Compliance**
   - Rebrand all UI, strings, icons, and about pages strictly to **Klyra**.
   - Keep full **GPL-3.0** compliance and credit upstream/derivative components cleanly in **Third-party licenses**.

---

## 8. Simple Karaoke Mode (Android & Windows — 2-Tier Engine, Clean UI)
**Goal:** A genuinely polished, effortless karaoke experience that *feels native* to Klyra's Liquid Glass (not a cluttered HTML-style dashboard or technical mixer).

### Core UX (1 Tap to Sing, Easy for Anyone)
- **Full-screen Lyrics Stage** reusing Klyra's real typography, album-art dynamic mesh backdrop, smooth word-by-word glow/bloom, and subtle **`● ● ●`** countdown dots before singing begins.
- **Minimal floating control bar** (collapsible / unobtrusive):
  - **One clear `Singer's Voice` slider** (`Instrumental` ↔ `Full song`) — Apple Music Sing simplicity.
  - **Plain-English Key shift** (`Lower` / `Original` / `Higher`).
  - **`More`** button tucking power-user controls away cleanly (never crowding the lyrics screen):
    - Cleaner voice removal (optional 4-Stem on-demand download)
    - Song speed (`1.0×`)
    - 4-Stem balance (`Voice`, `Instruments`, `Bass`, `Drums`) when stems are enabled
    - Lyric timing adjust (existing `LyricsOffsetSheet`)
- **Seamless actions:** Quick exit (`Done`), `Translate` / `Romanize`, and `Share Lyric Card` integration.
- **Quality & design bar:** Build directly with native Compose Liquid Glass materials, smooth spring animations, generous spacing, high contrast, and zero boxy/cluttered card styling.

### 2-Tier Audio Engine
1. **Tier 1 — Instant Vocal Reducer (0 MB download):** Real-time mid/side center-channel suppression + gentle vocal-band EQ dip inside `DspChain` / `DesktopAudioProcessors`. Works immediately on any song with near-zero CPU cost.
2. **Tier 2 — Optional 4-Stem Separation (On-demand download):** Studio-clean stems (`Vocals`, `Drums`, `Bass`, `Instruments`) kept **outside the default APK** so Android stays lightweight; cached locally per track once processed.
- *Explicitly deferred:* Live microphone pass-through/recording (high Android audio latency degrades singing feel).

---

## 9. Performance & Smoothness (Android & Windows)
**Goal:** Keep Klyra buttery smooth (60/120 FPS where supported), lightweight, and stutter-free even with Liquid Glass, animated backdrops, Karaoke, AutoMix, and Music Video enabled.

### Targets
- **Zero main-thread blocking:** Keep all disk, network, palette extraction, artwork decoding, and track analysis work strictly off the UI thread.
- **Minimal recompositions & frame drops:** Stabilize state flows, isolate frequently ticking playhead/progress reads to draw-only layers (`graphicsLayer` / `drawBehind`), and avoid needless redraws inside Now Playing, Queue, and Lyrics lists.
- **Smart artwork & video caching:** Keep in-flight request deduplication, byte-budgeted LRU caches, downsampled thumbnails for grid/queue rows, and pause decorative animations / Canvas video readbacks when paused or backgrounded.
- **Lighter APK & RAM footprint:** On-demand download for AutoMix ONNX models and optional 4-Stem separation; automatic memory release when Windows app is minimized.
- **Low-end / mid-range friendly:** Respect reduced-motion & reduced-dynamic-blur toggles with zero visual breakage, smooth scroll physics, and fast cold start.

---

## Suggested Implementation Order (Once Approved)
1. **Phase 1 — Landscape Art Mode & Giant Moon Vinyl Fix:** Fix the `NowPlayingScreen.kt` bypass so both modes work cleanly in Android landscape, tablets, and Windows desktop.
2. **Phase 2 — Organized Settings UI Redesign:** Reorganize `SettingsSheet.kt` and Windows `DesktopSettingsScreen` into the 7 clean categories with live summary values and search.
3. **Phase 3 — Windows Desktop UI Upgrade (`BitChord-Desktop-Revived` + `BitChord-PC`):** Adopt the refined Liquid Glass desktop shell, Mica/accent theming, artist-tinted pages, tray popup, taskbar controls, floating mini-player, and memory release on minimize — keeping Klyra branding.
4. **Phase 4 — Audio Fidelity Score & Bit-Perfect Guide:** Add live `0–100` score calculation, visual ring badge, Audio Fidelity Guide sheet, Bit-Perfect On/Off explainer cards, and Windows WASAPI Exclusive/ASIO path.
5. **Phase 5 — AutoMix 2.0 Core & Sync:** Filter/buffer lead-time accuracy, adaptive Smart DJ picker, pre-analysis cache, vocal-safe phrase locking, and on-demand ONNX download.
6. **Phase 6 — AutoMix Live UI & Harmonic Queue:** Live transition pill, style presets (`Smooth`, `Club/DJ`, `Quick Cut`, `Echo Out`), and Camelot-wheel Autoplay reordering.
7. **Phase 7 — Shareable Song / Lyric Card:** Card generator + IG/TikTok aspect presets + share/save flow.
8. **Phase 8 — Real Music Video Mode:** YouTube MV stream resolver, Now Playing `Audio / Video` toggle, fullscreen, PiP, and seamless background audio handoff (shared with Windows unified video engine).
9. **Phase 9 — Simple Karaoke Mode:** Tier 1 real-time vocal reducer + clean Apple Music Sing-grade Compose Liquid Glass UI + plain-English key control + optional Tier 2 on-demand 4-Stem engine inside `More`.
10. **Phase 10 — Performance & Smoothness Pass:** Profile frame drops, recompositions, startup time, artwork cache pressure, and RAM usage on both Android and Windows before cutting `v2.0-klyra.1`.

---

## Backlog (Add More Ideas Here)
- *(Ready for more ideas)*
