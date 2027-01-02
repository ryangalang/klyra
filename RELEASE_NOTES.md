# Klyra 2.0 (`v2.0-klyra.1`)

Android build 37 · Windows build 37 (`2.0.37`)

## What's New in Klyra 2.0
- **Fixed Art Mode & Giant Moon Vinyl Mode in Landscape (Android & Windows):** Dedicated two-column wide-screen layouts so neither mode reverts to Default when rotated or opened on Windows desktop. Original Klyra UI remains untouched as the default.
- **Simple Karaoke Mode (Live on Android & Windows):** Launch **Karaoke mode** from the 3-dot menu inside any layout. Uses zero-download real-time mid/side vocal suppression (`KaraokeVocalProcessor` on Android, `DesktopKaraokeVocal` on Windows) with one clear **Singer's Voice** slider (`Instrumental` ↔ `Full song`), real Android **Key / Pitch shift** (`Lower / Original / Higher`), countdown dots, synced lyrics, Share Lyric Card flow (PNG card on Android via `AndroidLyricsShareSheet`!), and a clean **More** sheet.
- **AutoMix 2.0 Upgrades (Android & Windows):**
  - Live **AutoMix pill** (`Mixing · BPM · Technique · Harmonic`) driven by Camelot Wheel key compatibility on both Android and Windows.
  - **AutoMix style selector** (`Smart DJ`, `Smooth`, `Club / DJ`, `Quick Cut`, `Echo Out`) in Settings on both Android and Windows.
  - **3-track ahead pre-analysis cache** in `CrossfadeController` so rapid skips stay smooth.
- **Audio Fidelity Score Ring & Bit-Perfect Guide (Android & Windows):** Live `0–100` fidelity ring inside **both** Android and Windows Audio Pipeline dialogs (`Bit-Perfect` green, `Direct Output` blue, `Original` white, `Bluetooth` purple, `Modified` amber) plus the full **Audio Fidelity & Bit-Perfect Guide** sheet in Settings.
- **Windows Liquid Glass 2.0, AMOLED & Polish:** Refined Liquid Glass default, **Dark / AMOLED Black** theme switcher (high-contrast), **`Ctrl + /`** keyboard shortcuts dialog, Klyra-branded tray menu, and memory trim when hidden to tray.
- **Organized Settings (Android & Windows):** Category filter chips right below the Settings search bar so every section is fast to find without removing any existing setting.

### Release Artifacts
- `Klyra-Android-arm64.apk`
- `Klyra-Android-universal.apk`
- `Klyra-Windows-x64-setup.exe`
- `SHA256SUMS.txt`
