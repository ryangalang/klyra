package com.music.bitchord.ui.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.music.bitchord.data.lyrics.LyricLine
import com.music.bitchord.data.lyrics.LyricsSource
import com.music.bitchord.data.model.Song
import com.music.bitchord.playback.PlaybackPosition
import com.music.bitchord.ui.haptics.Haptic
import com.music.bitchord.ui.haptics.rememberHaptics
import com.music.bitchord.ui.icons.BitChordIcons
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

/**
 * 01 / Art Mode – Orbital Thumb Hub.
 *
 * Stays 100% inside Art Mode when Queue or Lyrics is open (never falls back to
 * the Original Klyra controls/scrubber/volume bar).
 */
@Composable
internal fun ArtNowPlayingLayout(
    song: Song,
    artworkModel: Any?,
    artworkUrl: String?,
    sourceCaption: String,
    audioOutputLabel: String,
    lyrics: List<LyricLine>?,
    lyricsSubLines: List<LyricLine>?,
    lyricsSource: LyricsSource?,
    lyricsUnavailable: Boolean,
    lyricsPlayhead: LyricPlayhead,
    lyricsOffsetMs: Int,
    lyricsOpen: Boolean,
    queueOpen: Boolean,
    queue: List<Song>,
    queueIndex: Int,
    repeatMode: Int,
    shuffleEnabled: Boolean,
    autoplayEnabled: Boolean,
    position: PlaybackPosition,
    durationMs: Long,
    isPlaying: Boolean,
    isLoading: Boolean,
    isLiked: Boolean,
    showLike: Boolean,
    controlsLocked: Boolean,
    volumeLevel: Float,
    isForeground: Boolean,
    reducedMotion: Boolean,
    reduceDynamicBlur: Boolean,
    animationIntensity: Float,
    hazeState: HazeState,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToggleLike: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleAutoplay: () -> Unit,
    onJumpTo: (Int) -> Unit,
    onRemoveFromQueue: (Int) -> Unit,
    onMoveInQueue: (Int, Int) -> Unit,
    onClearQueue: () -> Unit,
    onQueueDragActiveChange: (Boolean) -> Unit,
    onOpenMenu: () -> Unit,
    onOpenLyricsProviders: () -> Unit,
    onSeekFraction: (Float) -> Unit,
    onSeekToLyric: (Long) -> Unit,
    onVolumeDrag: (Float) -> Unit,
    onVolumeRelease: () -> Unit,
    onToggleLyrics: () -> Unit,
    onToggleQueue: () -> Unit,
    onCloseSubViews: () -> Unit,
    onOpenAudioOutput: () -> Unit,
    onOpenPlaybackOrigin: () -> Unit,
    onOpenArtist: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberHaptics()
    var lyricClockMs by remember { mutableLongStateOf(position.positionMs) }
    LaunchedEffect(position, isPlaying, song.videoId) {
        lyricClockMs = position.positionMs
        while (isActive && isPlaying) {
            delay(250L)
            lyricClockMs = position.positionMs
        }
    }
    val activeLyricText = remember(lyrics, lyricClockMs, lyricsOffsetMs) {
        val list = lyrics.orEmpty()
        if (list.isEmpty()) null
        else {
            val idx = lastLineAtOrBefore(list, lyricClockMs - lyricsOffsetMs)
            list.getOrNull(idx)?.text?.takeIf { it.isNotBlank() }
                ?: list.firstOrNull { it.text.isNotBlank() }?.text
        }
    }

    val subView = when {
        lyricsOpen -> 1
        queueOpen -> 2
        else -> 0
    }

    androidx.compose.foundation.layout.BoxWithConstraints(modifier = modifier.fillMaxSize().background(Color(0xFF08090D))) {
        val isWideLandscape = maxWidth > maxHeight * 1.12f
        if (isWideLandscape) {
            Box(Modifier.fillMaxSize().hazeSource(hazeState)) {
                AmbientArtworkBackground(
                    imageUrl = artworkUrl,
                    isPlaying = isPlaying,
                    isForeground = isForeground,
                    reducedMotion = reducedMotion,
                    darkness = 0.44f,
                    animationIntensity = animationIntensity,
                )
            }
            val progressFrac = if (durationMs > 0L) (position.positionMs / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
            Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars).windowInsetsPadding(WindowInsets.navigationBars), contentAlignment = Alignment.Center) {
                ArtLandscapeBody(
                    song = song,
                    artworkModel = artworkModel,
                    sourceCaption = sourceCaption,
                    audioOutputLabel = audioOutputLabel,
                    activeLyricLine = activeLyricText,
                    lyrics = lyrics.orEmpty(),
                    lyricsSubLines = lyricsSubLines,
                    lyricsSource = lyricsSource,
                    lyricsUnavailable = lyricsUnavailable,
                    lyricsPlayhead = lyricsPlayhead,
                    queue = queue,
                    queueIndex = queueIndex,
                    subView = subView,
                    repeatMode = repeatMode,
                    shuffleEnabled = shuffleEnabled,
                    autoplayEnabled = autoplayEnabled,
                    position = position,
                    durationMs = durationMs,
                    progressFraction = progressFrac,
                    isPlaying = isPlaying,
                    isLoading = isLoading,
                    isLiked = isLiked,
                    showLike = showLike,
                    controlsLocked = controlsLocked,
                    volumeLevel = volumeLevel,
                    hazeState = hazeState,
                    reduceDynamicBlur = reduceDynamicBlur,
                    onPlayPause = onPlayPause,
                    onPrevious = onPrevious,
                    onNext = onNext,
                    onToggleLike = onToggleLike,
                    onToggleShuffle = onToggleShuffle,
                    onCycleRepeat = onCycleRepeat,
                    onToggleAutoplay = onToggleAutoplay,
                    onJumpTo = onJumpTo,
                    onRemoveFromQueue = onRemoveFromQueue,
                    onMoveInQueue = onMoveInQueue,
                    onClearQueue = onClearQueue,
                    onQueueDragActiveChange = onQueueDragActiveChange,
                    onOpenMenu = onOpenMenu,
                    onOpenLyricsProviders = onOpenLyricsProviders,
                    onSeekFraction = onSeekFraction,
                    onSeekToLyric = onSeekToLyric,
                    onVolumeDrag = onVolumeDrag,
                    onVolumeRelease = onVolumeRelease,
                    onToggleLyrics = onToggleLyrics,
                    onToggleQueue = onToggleQueue,
                    onCloseSubViews = onCloseSubViews,
                    onOpenAudioOutput = onOpenAudioOutput,
                    onOpenPlaybackOrigin = onOpenPlaybackOrigin,
                    onOpenArtist = onOpenArtist,
                )
            }
            return@BoxWithConstraints
        }
        // Source subtree blurred by the Liquid Glass buttons & pills
        Box(modifier = Modifier.fillMaxSize().hazeSource(hazeState)) {
            AmbientArtworkBackground(
                imageUrl = artworkUrl,
                isPlaying = isPlaying,
                isForeground = isForeground,
                reducedMotion = reducedMotion,
                darkness = if (subView == 0) 0.36f else 0.52f,
                animationIntensity = animationIntensity,
            )

            // Full-bleed album artwork across the FULL width (fixes 70% width crop bug!)
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .fillMaxHeight(if (subView == 0) 0.72f else 0.50f),
                contentAlignment = Alignment.Center,
            ) {
                if (artworkModel != null) {
                    AsyncImage(
                        model = artworkModel,
                        contentDescription = song.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        imageVector = BitChordIcons.MusicNote,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.28f),
                        modifier = Modifier.size(92.dp),
                    )
                }
            }

            // Smooth vertical dissolve into dark ambient lower zone + top legibility scrim
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.00f to Color.Black.copy(alpha = if (subView == 0) 0.42f else 0.68f),
                            0.14f to Color.Black.copy(alpha = if (subView == 0) 0.0f else 0.56f),
                            0.42f to Color.Black.copy(alpha = if (subView == 0) 0.04f else 0.74f),
                            0.60f to Color(0xFF0A0C12).copy(alpha = if (subView == 0) 0.72f else 0.88f),
                            0.74f to Color(0xFF090B11).copy(alpha = 0.92f),
                            1.00f to Color(0xFF07080C).copy(alpha = 0.96f),
                        ),
                    ),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 22.dp),
        ) {
            // Top bar: drag handle + "Playing from [Source]"
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenPlaybackOrigin)
                    .padding(top = 8.dp, bottom = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .width(38.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.45f)),
                )
                if (subView == 0) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = sourceCaption,
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Center region switches smoothly between Hero, Lyrics, and Queue
            // while keeping Art Mode's Orbital Hub, Waveform Scrubber & Dock intact!
            AnimatedContent(
                targetState = subView,
                transitionSpec = {
                    fadeIn(tween(260, easing = FastOutSlowInEasing)) togetherWith
                        fadeOut(tween(180, easing = FastOutSlowInEasing))
                },
                label = "art-mode-subview",
                modifier = Modifier.fillMaxWidth().weight(1f),
            ) { mode ->
                when (mode) {
                    1 -> Column(Modifier.fillMaxSize()) {
                        AltMiniTrackHeader(
                            song = song,
                            artworkModel = artworkModel,
                            isLiked = isLiked,
                            showLike = showLike,
                            hazeState = hazeState,
                            reduceDynamicBlur = reduceDynamicBlur,
                            onBackToHero = onCloseSubViews,
                            onToggleLike = onToggleLike,
                            onOpenMenu = onOpenMenu,
                        )
                        AltLyricsContent(
                            trackKey = song.videoId,
                            lines = lyrics.orEmpty(),
                            subLines = lyricsSubLines,
                            playhead = lyricsPlayhead,
                            looking = !lyricsUnavailable,
                            isPlaying = isPlaying && position.advancing,
                            lyricsSource = lyricsSource,
                            onSeekToLine = onSeekToLyric,
                            onOpenProviders = onOpenLyricsProviders,
                            onClose = onCloseSubViews,
                            hazeState = hazeState,
                            reduceDynamicBlur = reduceDynamicBlur,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    2 -> Column(Modifier.fillMaxSize()) {
                        AltMiniTrackHeader(
                            song = song,
                            artworkModel = artworkModel,
                            isLiked = isLiked,
                            showLike = showLike,
                            hazeState = hazeState,
                            reduceDynamicBlur = reduceDynamicBlur,
                            onBackToHero = onCloseSubViews,
                            onToggleLike = onToggleLike,
                            onOpenMenu = onOpenMenu,
                        )
                        AltQueueContent(
                            queue = queue,
                            queueIndex = queueIndex,
                            repeatMode = repeatMode,
                            shuffleEnabled = shuffleEnabled,
                            autoplayEnabled = autoplayEnabled,
                            controlsLocked = controlsLocked,
                            hazeState = hazeState,
                            reduceDynamicBlur = reduceDynamicBlur,
                            onToggleShuffle = onToggleShuffle,
                            onCycleRepeat = onCycleRepeat,
                            onToggleAutoplay = onToggleAutoplay,
                            onJumpTo = onJumpTo,
                            onRemoveFromQueue = onRemoveFromQueue,
                            onMoveInQueue = onMoveInQueue,
                            onClearQueue = onClearQueue,
                            onQueueDragActiveChange = onQueueDragActiveChange,
                            onClose = onCloseSubViews,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    else -> Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Bottom,
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(end = 8.dp, bottom = 6.dp)) {
                            Text(
                                text = song.title,
                                color = Color.White,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(2.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = song.artist,
                                    color = Color.White.copy(alpha = 0.72f),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false).clickable(onClick = onOpenArtist),
                                )
                                TruthfulQualityPill(
                                    hazeState = hazeState,
                                    reduceDynamicBlur = reduceDynamicBlur,
                                    compact = true,
                                )
                            }
                        }
                    }
                }
            }

            // Consistent Art Mode lower control zone (lyric preview + waveform + Orbital Thumb Hub)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(
                    modifier = Modifier.weight(1f).padding(bottom = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    if (subView == 0) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    haptics.play(Haptic.Tick)
                                    onToggleLyrics()
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = activeLyricText ?: "View lyrics",
                                color = if (activeLyricText != null) Color.White.copy(alpha = 0.90f) else Color.White.copy(alpha = 0.55f),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = "Open lyrics",
                                tint = Color.White.copy(alpha = 0.65f),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    } else if (!activeLyricText.isNullOrBlank()) {
                        Text(
                            text = activeLyricText,
                            color = AltWarmGold.copy(alpha = 0.90f),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    WaveformScrubber(
                        trackKey = song.videoId,
                        position = position,
                        durationMs = durationMs,
                        isPlaying = isPlaying,
                        enabled = !controlsLocked,
                        onSeekFraction = onSeekFraction,
                        barCount = 34,
                        waveHeight = 34.dp,
                    )
                }

                OrbitalThumbHub(
                    isPlaying = isPlaying,
                    isLoading = isLoading,
                    isLiked = isLiked,
                    showLike = showLike,
                    controlsLocked = controlsLocked,
                    volumeLevel = volumeLevel,
                    hazeState = hazeState,
                    reduceDynamicBlur = reduceDynamicBlur,
                    onPlayPause = onPlayPause,
                    onPrevious = onPrevious,
                    onNext = onNext,
                    onToggleLike = onToggleLike,
                    onOpenMenu = onOpenMenu,
                    onVolumeDrag = onVolumeDrag,
                    onVolumeRelease = onVolumeRelease,
                )
            }

            Spacer(Modifier.height(10.dp))

            // Bottom Dock: Lyrics (left), Audio Output Pill (center), Queue (right)
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .then(
                            if (lyricsOpen) Modifier.clip(CircleShape).background(Color.White)
                            else Modifier.liquidGlass(
                                shape = CircleShape,
                                hazeState = hazeState,
                                blurRadius = 22.dp,
                                tintAlpha = 0.42f,
                                borderAlpha = 0.24f,
                                elevation = 4.dp,
                                reduceDynamicBlur = reduceDynamicBlur,
                            ),
                        )
                        .clickable {
                            haptics.play(Haptic.Tick)
                            onToggleLyrics()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChatBubbleOutline,
                        contentDescription = "Lyrics",
                        tint = if (lyricsOpen) Color(0xFF0D0F14) else Color.White.copy(alpha = 0.88f),
                        modifier = Modifier.size(20.dp),
                    )
                }

                Row(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .padding(horizontal = 10.dp)
                        .liquidGlass(
                            shape = RoundedCornerShape(50),
                            hazeState = hazeState,
                            blurRadius = 24.dp,
                            tintAlpha = 0.45f,
                            borderAlpha = 0.26f,
                            elevation = 6.dp,
                            reduceDynamicBlur = reduceDynamicBlur,
                        )
                        .clickable {
                            haptics.play(Haptic.Tick)
                            onOpenAudioOutput()
                        }
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Headphones,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.88f),
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = audioOutputLabel,
                        color = Color.White.copy(alpha = 0.92f),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .then(
                            if (queueOpen) Modifier.clip(CircleShape).background(Color.White)
                            else Modifier.liquidGlass(
                                shape = CircleShape,
                                hazeState = hazeState,
                                blurRadius = 22.dp,
                                tintAlpha = 0.42f,
                                borderAlpha = 0.24f,
                                elevation = 4.dp,
                                reduceDynamicBlur = reduceDynamicBlur,
                            ),
                        )
                        .clickable {
                            haptics.play(Haptic.Tick)
                            onToggleQueue()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                        contentDescription = "Queue",
                        tint = if (queueOpen) Color(0xFF0D0F14) else Color.White.copy(alpha = 0.88f),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}
