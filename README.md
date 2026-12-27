<div align="center">

<br/>

<img src="branding/rhythm-icon.png" alt="Klyra app icon" width="128" />

# Klyra

### Every song, a little closer.

<br/>

[![Latest release](https://img.shields.io/github/v/release/ryangalang/klyra?style=for-the-badge&labelColor=0d1117&color=ffffff)](https://github.com/ryangalang/klyra/releases)
[![License](https://img.shields.io/github/license/ryangalang/klyra?style=for-the-badge&labelColor=0d1117&color=555555)](LICENSE)
[![Downloads](https://img.shields.io/github/downloads/ryangalang/klyra/total?style=for-the-badge&labelColor=0d1117&color=8b5cf6)](https://github.com/ryangalang/klyra/releases)

<br/>

[**Download**](#download) · [**Features**](#features) · [**Docs**](#documentation) · [**Disclaimer**](#disclaimer) · [**License**](#license)

<br/>

</div>

> [!IMPORTANT]
> Klyra is an independent third-party music player and is not affiliated with, endorsed by, or connected to Google, YouTube, Spotify, or any other streaming platform. Use it at your own discretion.

---

<div align="center">

<img src="branding/klyra-desktop-home.png" alt="Klyra for Windows Home screen with Liquid Glass sidebar, Recents, Albums & singles, and floating playback bar" width="100%" />

<h1><a id="features"></a>Features</h1>

<table>
  <tr>
    <td width="50%" valign="top">

#### Playback & Audio
- **Streaming & local library** — play from YouTube Music, configured lossless sources, offline downloads, and local files.
- **Gapless playback & crossfade** — adjustable 0–12s equal-power crossfade and smart IPv4 DNS fallback with dual-source race fetching.
- **Smart track buffering** — optional full-track pre-cache toggle (*Settings → Playback*) for uninterrupted seeks.
- **10-band ISO EQ & AutoEQ** — `31 Hz–16 kHz`, Bass Boost, Loudness contour, AutoEQ profile import, and per-device EQ memory.
- **Audio pipeline & diagnostics** — codec, bitrate, sample rate, bit depth, and source indicator with secret-redacted error logs.
- **Background playback & media controls** — foreground media session, sleep timer, playback speed (`0.5×–2.0×`), and Windows media keys.

#### Library, Sync & Updates
- **Smart playlists & duplicate detection** — Most Played, Recently Added, Top 50 This Month, Lossless Only, Downloaded Only, Never Played, and Favorites by Genre.
- **Keep liked songs downloaded** — Wi-Fi-aware automatic offline retention with configurable storage cap.
- **Cross-device cloud sync** — optional Klyra Supabase account sync for likes, playlists, and conflict-safe monthly Replay stats.
- **In-app updates** — checks GitHub Releases automatically and manually from *Settings → About*, with SHA-256, package ID, version, and signing-certificate verification before install.

    </td>
    <td width="50%" valign="top">

#### Liquid Glass Experience
- **Liquid Glass (default)** — frosted translucent surfaces, dynamic artwork-driven mesh gradients, and smooth animations.
- **Optional Now Playing styles (experimental)** — Liquid Glass stays default; optional alternate styles can be tested in *Settings → Appearance → Now Playing*.
- **Immersive lock-screen player** — frosted backdrop with toggleable **Large Glass Clock** and **Compact Clock**, scrubber, and full transport controls.
- **Home & Library refresh** — category filter chips on Home plus live search, filter chips (`All`, `Playlists`, `Albums`, `Artists`, `Pinned`), item count badge, and List ↔ Grid toggle on Library.

#### Lyrics & Integrations
- **Synchronized & word-level lyrics** — multi-provider lookup with `[bg:...]` background vocals, translation support, and manual LRCLIB search sheet.
- **Accounts & scrobbling** — optional YouTube Music, Spotify playlist import, Last.fm, ListenBrainz (with persistent offline retry queue), Discord Rich Presence, Google Cast, and Android Auto.
- **Performance optimizations** — draw-phase animations, paused canvas readback suppression, `O(log n)` lyric lookup, deduplicated desktop artwork cache, reusable audio decoder buffer, and debounced disk writes.

    </td>
  </tr>
</table>

</div>

---

<div align="center">

<h1><a id="download"></a>Download</h1>

Grab the latest Android APK or Windows installer from the [**Klyra Releases**](https://github.com/ryangalang/klyra/releases) page:

| Platform | Asset | Notes |
| --- | --- | --- |
| **Android (ARM64)** | `Klyra-Android-arm64.apk` | Recommended for most modern Android phones |
| **Android (Universal)** | `Klyra-Android-universal.apk` | Fallback for any CPU architecture |
| **Android (ARMv7)** | `Klyra-Android-arm32.apk` | Older 32-bit Android devices |
| **Android (x86_64)** | `Klyra-Android-x64-emulator.apk` | Emulators & x86_64 devices |
| **Windows (Installer)** | `Klyra-Windows-x64-setup.exe` | Standard x64 installer |
| **Windows (Portable)** | `Klyra-Windows-x64.zip` | Extract and run |

Sideloading on Android requires enabling **Install unknown apps** for your browser or Klyra (for in-app updates). Verify downloads with `SHA256SUMS.txt` attached to each release.

</div>

---

<div align="center">

<h1><a id="documentation"></a>Documentation</h1>

[**Release Notes**](RELEASE_NOTES.md) · [**Klyra Overview**](KLYRA.md) · [**Build Guide**](KLYRA_BUILD.md) · [**Changes**](KLYRA_CHANGES.md) · [**Test Report**](KLYRA_TEST_REPORT.md) · [**Desktop Notes**](DESKTOP.md)

</div>

---

<div align="center">

<h1><a id="disclaimer"></a>Disclaimer & Legal Notice</h1>

Klyra is an independent third-party audio player and client. It is **not** affiliated with Google LLC, YouTube Music, Spotify, Discord, or any of their parent companies.

* **No Media Hosting:** Klyra does not host, upload, or distribute copyrighted music files. It plays local files or streams media directly from user-configured or user-authenticated APIs.
* **User Responsibility:** Users are responsible for complying with applicable copyright laws and third-party terms of service.
* **Copyleft:** Klyra is free software distributed under the GNU GPLv3 along with its corresponding source code.

</div>

---

<div align="center">

<h1><a id="license"></a>License & Attribution</h1>

This project is licensed under the **GNU General Public License v3.0 (GPLv3)**. See [LICENSE](LICENSE) for full terms.

Klyra is a modified GPLv3 derivative of [BitChord](https://github.com/kushagrasinghx/BitChord) and includes third-party open-source components and lyrics providers credited inside the app under *Settings → About → Open-source licenses*.

</div>
