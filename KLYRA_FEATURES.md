# Klyra Music Player — Complete Feature List

> **Verified from active production repo:** `klyra-foundation`
> **Current Version:** `1.8-klyra.13` (Android build `36` · Windows `1.8.36`)
> **Platforms:** Android (`app/`) & Windows Desktop (`desktopApp/`) with shared Kotlin Multiplatform core (`shared/`, `sharedUi/`)
> **License:** GPL-3.0

---

## 1. Audio Playback Engine
- **Dual-platform playback:** Media3/ExoPlayer + custom DSP on Android (`PlaybackService.kt`), custom FFmpeg-based decoder & audio sink on Windows (`DesktopAudioEngine.kt`, `DesktopAudioDecoder.kt`, `DesktopAudioSink.kt`).
- **Stream reliability & recovery:** Automatic fallback (`PlaybackFallback.kt`), smart chunked streaming (`ChunkedDataSource.kt`, `DesktopRangeStream.kt`), adaptive caching (`AudioCache.kt`, `DynamicLruCacheEvictor.kt`, `DesktopMediaCache.kt`), quality upgrade flow (`QualityUpgrade.kt`), and audio/video *recording* swap (`OriginalVersion.kt` / `DesktopOriginalVersion.kt`).
- **Queue management:** Persistent queue (`QueueCoordinator.kt`, `DesktopQueue.kt`), drag-to-reorder, play next / add to queue, queue history (`QueueHistory.kt`), smart shuffle (`QueueShuffle.kt`), repeat modes (`Off` / `All` / `One`), and **Autoplay** (`Autoplay.kt`, `DesktopAutoplay.kt`) with *Don't repeat suggestions*.
- **Controls & quality of life:** Playback speed control (`DesktopAudioSpeed.kt`), gapless playback, skip silence, sleep timer (`SleepTimer.kt`, `DesktopSleepTimer.kt` — minutes or end-of-track), background playback, and resume last played (`LastPlayed.kt`).
- **Audio version toggle:** `Convert to video` / `Convert to audio` swaps the underlying **audio recording** between album audio and MV audio (no full MV video player yet).

---

## 2. AutoMix, Crossfade & DSP
- **Crossfade & AutoMix engine:** Dual-player equal-power crossfade (`CrossfadeController.kt`), beatmatching / tempo stretch, phase lock, tempo ease-back, and ONNX track analysis (`DesktopTrackAnalyzer.kt`, `DesktopAnalysisRuntime.kt`).
- **Transition DSP (`TransitionFilterProcessor.kt`, `DesktopTransitionEcho.kt`, `DesktopTransitionRide.kt`):**
  - 24 dB/oct Butterworth low-pass & high-pass filter sweeps
  - Bass swap
  - Echo-out delay tail
- **Equalizer & AutoEQ:**
  - 10-band ISO equalizer (`EqualizerProcessor.kt`, `EqualizerScreen.kt`, `TenBandAutoEqPanel.kt`, `DesktopEqualizer.kt`, `DesktopEqualizerUi.kt`)
  - Custom presets & AutoEQ profile support
- **Loudness & Spatial Audio:**
  - Per-player loudness normalization / ReplayGain (`LoudnessProcessor.kt`)
  - Spatial audio processing (`SpatialAudioProcessor.kt`)
- **Output precision:** Float/PCM boundary pipeline (`DspChain.kt`, `PcmBoundary.kt`, `PcmEncoding.kt`, `PrecisionAudioSink.kt`).

---

## 3. Lossless, Hi-Res & Audio Pipeline
- **Truthful codec detection (`NerdStats.kt`):** Shows actual decoded codec, bitrate, sample rate, bit depth, and source — never fakes `Lossless` / `Hi-Res Lossless` on lossy YouTube Opus/AAC streams.
  - `Lossless`: `FLAC`, `ALAC`, `WAV`/`raw`, `DSD` (16-bit / 44.1–48 kHz)
  - `Hi-Res Lossless`: lossless `> 16-bit` or `> 48 kHz`
- **Animated quality badges:** Interlocking dual sine-wave glyph + shimmer (`TruthfulQualityPill` in `AltNowPlayingViews.kt`, `PlayerControls.kt`) when playing genuine lossless audio.
- **USB DAC & Audio Output:**
  - Prefer USB DAC / direct audio probing (`DirectAudioProbe.kt`, `LosslessOutput.kt`, `OutputNegotiator.kt`, `AAudioEvaluation.kt`, `AudioOutputPolicy.kt`, `AudioOutputSheet.kt`, `DesktopAudioDevices.kt`, `DesktopWindowsAudio.kt`).
  - **Bluetooth codec / output status checks** (`AudioOutputStatus.kt`, `AudioOutputLabels.kt`).
- **Live Audio Pipeline readout (`DesktopAudioPipeline.kt`, `DesktopAudioPipelineUi.kt`):** Track Info, Source, Format, Bit Depth, Sample Rate, Bitrate, PCM Data Rate, Decoder, Resampler, DSP/EQ, Loudness, Output Device, Output API, and `Bit-exact` status.
- **Stats for nerds:** Optional inline codec/bitrate/sample-rate readout.

---

## 4. Now Playing Layouts & Visuals
- **Three user-selectable layouts** (accessible from the **Now Playing Layout** row right below `Convert to video` in the 3-dot menu, via upgraded `LayoutPickerSheet.kt` with tall phone-frame previews & light/dark theme support):
  1. **Original Klyra UI (Default)** — Liquid Glass experience with album art, lyrics, queue, and full controls.
  2. **Art Mode – Orbital Thumb Hub** (`ArtNowPlayingLayout.kt`, `OrbitalThumbHub.kt`) — full-bleed edge-to-edge artwork dissolving into ambient gradient, waveform scrubber, glowing Play/Pause with rotary volume ring, orbital control arc, bottom dock (`Lyrics`, output device pill, `Queue`).
  3. **Giant Moon Vinyl Mode** (`GiantMoonVinylLayout.kt`, `VinylRecordComponent.kt`) — oversized left-anchored glossy spinning vinyl with active artwork center label, animated brushed-silver tonearm, dual-line synced lyrics, truthful quality pill, waveform scrubber, transport, and horizontal volume slider (no `33⅓ RPM` badge as of `1.8-klyra.13`).
- **Consistent Queue & Lyrics in every mode** (`AltNowPlayingViews.kt`): Opening Queue or Lyrics keeps Art Mode / Vinyl Mode active instead of reverting to default (in portrait; landscape fix planned for Klyra 2.0).
- **Dynamic ambient backgrounds:** Artwork Palette extraction & animated gradients (`AmbientArtworkBackground.kt`, `ArtworkMeshBackdrop.kt`, `MeshGradient.kt`, `DesktopArtworkMesh.kt`, `DesktopArtworkPalette.kt`).
- **Liquid Glass system:** Blur & translucent surfaces (`LiquidGlassModifier.kt`) with reduced-motion / reduced-dynamic-blur options.
- **Animated artwork / Canvas:** Looping cover art videos including **Spotify Canvas** auth (`SpotifyCanvasAuthScreen.kt`, `DesktopCanvas*.kt`, `DesktopSpotifyCanvas.kt`).
- **Lock Screen Player & Landscape Player:** Dedicated `LockScreenPlayerActivity.kt` (Android) and polished two-column `LandscapePlayer.kt` (tablets & Windows full-screen).

---

## 5. Lyrics System
- **Synchronized lyrics:** Timed lyrics with smooth focus & clock (`LyricClock.kt`, `LyricFocus.kt`, `PlayerLyrics.kt`), word-level/syllable highlighting, and background vocals.
- **Multi-provider lyrics sources:** Configurable provider priority order (`LyricsProviderSheet.kt`, `DesktopLyricsSourcesUi.kt`, `DesktopLyricsClient.kt`).
- **Translation & Romanization:** Inline toggles with language picker (`DesktopTranslationLanguageUi.kt`, `DesktopTranslationSetting.kt`).
- **Manual lyrics search & offset:** Search with corrected title/artist (`ManualLyricsSheet.kt`) and per-song timing offset (`LyricsOffsetSheet.kt`).
- **Lyrics sharing:** `LyricsShare.kt` helper inside player UI.
- **Local / embedded lyrics:** Reads embedded ID3v2 / file lyrics (`DesktopEmbeddedLyrics.kt`).
- **Side panel lyrics (Desktop):** Open synced lyrics beside browsing views (`PlayerSidePanels.kt`).

---

## 6. Library, Playlists, Local Music & Offline
- **Library screens:** Songs, Albums, Artists, Playlists, Subscriptions (`LibraryScreen.kt`, `DetailScreen.kt`, `LibraryPhoneParts.kt`, `KlyraLibrarySection.kt`).
- **History & Downloads:** Dedicated listening history (`HistoryScreen.kt`) and download manager/queue (`DesktopDownloadManager.kt`, `DesktopDownloadManagerUi.kt`, `DesktopDownloadQueue.kt`, `DesktopManifestDownload.kt`).
- **Local music playback:** Folder scanner, watcher, non-music audio filter (`LocalMusicScreen.kt`, `DesktopLocalMusic.kt`, `DesktopLocalMusicWatcher.kt`).
- **Playlist management:** Local & account playlists, add/remove/save playlists, Spotify library import (`SpotifyLibraryScreen.kt`).
- **Artist credits & links:** Clickable multi-artist credits & album links (`ArtistCredits.kt`).

---

## 7. Home, Explore, Search & Replay Stats
- **Home screen:**
  - Shared/Android `HomeScreen.kt` with personalized shelves, recents, and pagination.
  - Windows `DesktopHomeScreen.kt` (`1.8-klyra.13`) with time-based greeting, **Pick up where you left off** hero card, **Jump back in** 2-column grid, circular **Artists** row, and live shelves.
- **Explore:** Moods & genres browsing (`ExploreScreen.kt`).
- **Search:** Live suggestions, typeahead playable results, search history, filters (`SearchScreen.kt`, `DesktopSearchClient.kt`), and **`Ctrl+K`** quick focus on Windows.
- **Listening Stats / Replay:** Top songs, artists, albums, time-period views (`DesktopListeningStats.kt`, `DesktopReplayUi.kt`, `ReplayStatsSync.kt`).

---

## 8. Streaming Sources & Addons
- **YouTube Music:** Primary streaming, browsing, search, account library, PoToken WebView support (`PoTokenWebView.kt`, `DesktopPoTokenWebView.kt`, `DesktopYouTubeAuth.kt`, `DesktopYouTubeSession.kt`).
- **JioSaavn:** Additional source integration (`data/jiosaavn/`, `DesktopJioSaavn.kt`).
- **Third-party Addons:** Configurable addon servers with custom URL / `manifest.json`, drag-to-reorder priority, enable/disable, and health test (`SourcesScreen.kt`, `DesktopAddon.kt`, `DesktopSourceConfig.kt`, `DesktopSourceRegistry.kt`).
- **Self-hosted / Network shares:** **WebDAV** (`data/webdav/`) and **SMB** (`data/smb/`, `SmbDataSource.kt`).
- **Spotify:** Library & Canvas integration (`data/spotify/`, `SpotifyLibraryScreen.kt`, `SpotifyCanvasAuthScreen.kt`).

---

## 9. Account, Sync, Social & Integrations
- **Klyra Cloud (Supabase):** Account sign-in, library sync, conflict-safe merging, and Replay stats sync (`Cloud.kt`, `KlyraAccount.kt`, `KlyraSongLibrary.kt`, `LibraryMerge.kt`, `ReplayStatsSync.kt`, `KlyraAccountCard.kt`, `KlyraCloudSetup.kt`).
- **Listen Together (Parties):** Synchronized group listening, host/join, server editor, member sheet, personal queue stash, party sync (`ListenTogetherScreen.kt`, `ListenTogetherSheets.kt`, `ListenTogetherMembersSheet.kt`, `PartyServerEditor.kt`, `PartySync.kt`, `DesktopListenTogether*.kt`, `DesktopPartySync.kt`).
- **Scrobbling:** **Last.fm** & **ListenBrainz** (with credentials/token setup and scrobble settings — `AccountAndScrobblingScreen.kt`, `data/scrobbling/`, `DesktopScrobbling.kt`, `DesktopScrobbleSettings.kt`).
- **Discord Rich Presence:** Activity status with optional audio quality specs (`DiscordScreen.kt`, `data/discord/`, `DesktopDiscordIpc.kt`, `DesktopDiscordRpc.kt`, `DesktopDiscordSettings.kt`).
- **Android Platform Integrations:** Home screen widgets (`widget/`), Android Auto media session support, Google Cast / audio routing, deep links (`PlayerDeepLink.kt`, `MusicLink.kt`).

---

## 10. Windows Desktop Features
- **Current Shell (`1.8-klyra.13`):** Matte dark charcoal layout with collapsible sidebar (`DesktopNavigation.kt`), top search bar (`Ctrl+K`), bottom transport bar (like, download, shuffle, transport, repeat, scrubber, output, lyrics, queue, volume), and right-side **Queue / Lyrics** panel with **Autoplay** switch (`DesktopSidePanel.kt`).
- **Optional glass/window materials:** Mica / Acrylic backdrop support (`DesktopWindowBackdrop.kt`), native caption/frame controls (`DesktopWindowChrome.kt`, `DesktopWindowsFrame.kt`, `DesktopNativeCaption.kt`, `DesktopWindowMode.kt`).
- **OS integration:** Windows media controls / SMTC (`DesktopWindowsMedia.kt`), Linux MPRIS (`DesktopMpris.kt`), system tray icon & menu (`DesktopAwtTray.kt`, `DesktopTrayMenu.kt`), keyboard shortcuts (`MediaPlayPause`, `MediaNext`, `MediaPrevious`, `Alt+Left`, `Ctrl+K`, `Escape`), browser cookie sign-in (`DesktopBrowserCookies.kt`, `DesktopBrowserSignIn.kt`), QR code helper (`DesktopQrCode.kt`).
- **Artwork & scrolling:** In-flight artwork deduplication (`DesktopArtwork.kt`), byte-budget LRU (`DesktopByteBudgetLru.kt`), custom horizontal scrolling (`DesktopHorizontalScroll.kt`), hover states (`DesktopHover.kt`).

---

## 11. In-App Updater, Security & Maintenance
- **In-App Updates (`KlyraReleases.kt`, `DesktopUpdateChecker.kt`, `DesktopUpdateDialog.kt`):**
  - Checks `https://api.github.com/repos/ryangalang/klyra/releases/latest` (ignores drafts & pre-releases).
  - Enforces tag pattern `[0-9]+\.[0-9]+-klyra\.[0-9]+`.
  - Verifies **exact file size + SHA-256 digest** before offering install.
  - Android: installs matching `Klyra-Android-arm64.apk` or `Klyra-Android-universal.apk`.
  - Windows: downloads `Klyra-Windows-x64-setup.exe` with progress bar, plus manual **Check for updates** button in Settings → About.
- **Security & Diagnostics:**
  - Windows credential protection / DPAPI (`WindowsCredentialStore.kt`, `DesktopWindowsCrypto.kt`, `DesktopSecretStore.kt`).
  - Redacted playback error log (`DesktopTrackLog.kt` + secret redaction for tokens/headers/query secrets).
  - Third-party licenses & GPLv3 attribution (`KlyraAbout.kt`, `DesktopLicenses.kt`).

---

## 12. Planned for Klyra 2.0
See [BIG_UPDATE_PLAN.md](BIG_UPDATE_PLAN.md) for the full upcoming roadmap:
- Fix **Art Mode** & **Giant Moon Vinyl Mode** in landscape (Android & Windows)
- Organized **Settings UI Redesign** (7 categories + search + live summaries)
- Windows Desktop UI upgrade based on **`BitChord-Desktop-Revived`** (GPL-3.0)
- **Audio Fidelity Score Ring (`0–100`)** & **Bit-Perfect On/Off Guide**
- **AutoMix 2.0** (vocal-safe blending, Camelot harmonic matching, zero-latency `leadUs` sync, Smart DJ adaptive transitions, on-demand ONNX, pre-analysis cache)
- **Shareable Song / Lyric Card** polish (`9:16` / `1:1` + Klyra watermark)
- **Real Music Video Mode** (official MV playback, PiP, auto-audio on background)
