# Klyra 1.8-klyra.10

Android build 33 · Windows package 1.8.35

## New BitChord v1.11 / v1.12 Upgrades (Klyra Branding)
- **Immersive Lock Screen Player (v1.12 style):** Rebuilt `LockScreenPlayerActivity` with layered frosted glass backdrop, **Large Glass Clock vs Compact Clock** toggle (saved in *Settings → Appearance*), full transport controls (Shuffle, Prev, Play/Pause, Next, Repeat), elapsed & remaining scrubber, and swipe-up return gesture — while keeping device security intact.
- **Home Category Filter Chips (v1.11 / v1.12 style):** Added pill-shaped category chips (`All`, `Recents`, `Mixes`, `Albums`, `Songs`, `Discover`) under the Home title for instant client-side shelf filtering with zero extra network calls.
- **Library Search, Filter Chips & List/Grid Toggle (v1.12 style):** Added live search across saved playlists/albums/artists, filter chips (`All`, `Playlists`, `Albums`, `Artists`, `Pinned`), item count indicator, and List ↔ Grid toggle right inside Library.
- **Smart Track Buffering (v1.12 style):** Added optional *Smart track buffering* toggle under *Settings → Playback* (off by default) that pre-caches the full track locally to eliminate drops and buffering on seeks.
- **Upgraded In-App Update System:** Added explicit **Check for updates** control and live status (`Checking…`, `Up to date`, `Update available`, error messages) inside *Settings → About*, plus modern non-deprecated APK installer intent (`ACTION_VIEW` on API 29+) with missing-file, SHA-256, package ID, increasing `versionCode`, and signing-certificate checks.

## Retained from 1.8-klyra.9
- Optional **Vinyl Turntable** & **Cassette Player** Now Playing styles (**Liquid Glass remains default**).
- **10-Band ISO EQ & AutoEQ** (`31 Hz–16 kHz`, Bass Boost, Loudness contour, GraphicEQ/ParametricEQ import, per-device EQ memory).
- **Manual Lyrics Search** + `[bg:...]` background-vocal LRC parsing.
- **Smart Playlists, Search Filters & Duplicate Detection** inside Klyra Library.
- **Keep Liked Songs Downloaded** + offline storage cap policy.
- **Persistent Scrobble Retry Queue** (`ScrobbleQueue`) + safe JSON ListenBrainz client.
- **Smart IPv4 DNS Fallback**, **Dual-Source Race Fetching**, and **Secret Redaction** in diagnostic logs.
- **Unified Replay Stats Cloud Sync** (`stats:YYYY-MM:<deviceId>` + `002_replay_stats.sql`).
