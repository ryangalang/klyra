package com.music.bitchord.ui.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeMute
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.bitchord.data.lyrics.LyricLine
import com.music.bitchord.data.lyrics.LyricsSource
import com.music.bitchord.data.model.Song
import com.music.bitchord.playback.PlaybackPosition
import com.music.bitchord.ui.haptics.Haptic
import com.music.bitchord.ui.haptics.rememberHaptics
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.roundToInt

/**
 * 02 / Giant Moon Vinyl Mode.
 *
 * Stays 100% inside Giant Moon Vinyl Mode when Queue or Lyrics is open — keeps
 * the same ambient backdrop, truthful Hi-Res Lossless / Lossless / codec pill,
 * full-width waveform scrubber, transport buttons, horizontal Liquid Glass
 * volume capsule, and bottom dock.
 */
@Composable
internal fun GiantMoonVinylLayout(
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

    val (activeLine, nextLine) = remember(lyrics, lyricClockMs, lyricsOffsetMs) {
        val list = lyrics.orEmpty().filter { it.text.isNotBlank() && !it.isGap }
        if (list.isEmpty()) {
            null to null
        } else {
            val idx = lastLineAtOrBefore(list, lyricClockMs - lyricsOffsetMs)
            if (idx < 0) list.getOrNull(0)?.text to list.getOrNull(1)?.text
            else list.getOrNull(idx)?.text to list.getOrNull(idx + 1)?.text
        }
    }

    val progressFraction = if (durationMs > 0L) {
        (position.positionMs / durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val playScale by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0.94f,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
        label = "moon-play-scale",
    )

    val subView = when {
        lyricsOpen -> 1
        queueOpen -> 2
        else -> 0
    }

    androidx.compose.foundation.layout.BoxWithConstraints(modifier = modifier.fillMaxSize().background(Color(0xFF07080C))) {
        val isWideLandscape = maxWidth > maxHeight * 1.12f
        if (isWideLandscape) {
            Box(Modifier.fillMaxSize().hazeSource(hazeState)) {
                AmbientArtworkBackground(
                    imageUrl = artworkUrl,
                    isPlaying = isPlaying,
                    isForeground = isForeground,
                    reducedMotion = reducedMotion,
                    darkness = 0.48f,
                    animationIntensity = animationIntensity,
                )
            }
            Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars).windowInsetsPadding(WindowInsets.navigationBars), contentAlignment = Alignment.Center) {
                GiantMoonVinylLandscapeBody(
                    song = song,
                    artworkModel = artworkModel,
                    sourceCaption = sourceCaption,
                    audioOutputLabel = audioOutputLabel,
                    activeLine = activeLine,
                    nextLine = nextLine,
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
                    progressFraction = progressFraction,
                    isPlaying = isPlaying,
                    isLoading = isLoading,
                    isLiked = isLiked,
                    showLike = showLike,
                    controlsLocked = controlsLocked,
                    volumeLevel = volumeLevel,
                    isForeground = isForeground,
                    reducedMotion = reducedMotion,
                    animationIntensity = animationIntensity,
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
                    onOpenAudioOutput = onOpenAudioOutput,
                    onOpenPlaybackOrigin = onOpenPlaybackOrigin,
                    onOpenArtist = onOpenArtist,
                )
            }
            return@BoxWithConstraints
        }
        Box(modifier = Modifier.fillMaxSize().hazeSource(hazeState)) {
            AmbientArtworkBackground(
                imageUrl = artworkUrl,
                isPlaying = isPlaying,
                isForeground = isForeground,
                reducedMotion = reducedMotion,
                darkness = if (subView == 0) 0.44f else 0.56f,
                animationIntensity = animationIntensity,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars),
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
                        .background(Color.White.copy(alpha = 0.42f)),
                )
                if (subView == 0) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = sourceCaption,
                        color = Color.White.copy(alpha = 0.84f),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Main content switches smoothly between Vinyl Hero, Lyrics, and Queue
            // while keeping Giant Moon Vinyl's waveform, controls, volume capsule & dock intact!
            AnimatedContent(
                targetState = subView,
                transitionSpec = {
                    fadeIn(tween(260, easing = FastOutSlowInEasing)) togetherWith
                        fadeOut(tween(180, easing = FastOutSlowInEasing))
                },
                label = "moon-vinyl-subview",
                modifier = Modifier.fillMaxWidth().weight(1f),
            ) { mode ->
                when (mode) {
                    1 -> Column(Modifier.fillMaxSize().padding(horizontal = 22.dp)) {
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
                    2 -> Column(Modifier.fillMaxSize().padding(horizontal = 22.dp)) {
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
                    else -> Box(modifier = Modifier.fillMaxSize()) {
                        VinylRecordComponent(
                            trackKey = song.videoId,
                            artworkModel = artworkModel,
                            isPlaying = isPlaying,
                            progress = progressFraction,
                            isForeground = isForeground,
                            reducedMotion = reducedMotion,
                            animationIntensity = animationIntensity,
                            hazeState = hazeState,
                            reduceDynamicBlur = reduceDynamicBlur,
                            modifier = Modifier.fillMaxSize(),
                        )

                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .fillMaxWidth(0.47f)
                                .padding(end = 20.dp, bottom = 12.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    haptics.play(Haptic.Tick)
                                    onToggleLyrics()
                                }
                                .padding(vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            horizontalAlignment = Alignment.End,
                        ) {
                            Text(
                                text = activeLine ?: "Tap to view lyrics",
                                color = if (activeLine != null) AltWarmGold else Color.White.copy(alpha = 0.72f),
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                lineHeight = 20.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (!nextLine.isNullOrBlank()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = nextLine,
                                        color = Color.White.copy(alpha = 0.56f),
                                        fontSize = 13.sp,
                                        lineHeight = 17.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.ChevronRight,
                                        contentDescription = "Open lyrics",
                                        tint = Color.White.copy(alpha = 0.55f),
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Track Info (hero only) + consistent Waveform + Transport + Volume + Bottom Dock
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (subView == 0) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Text(
                                text = song.title,
                                color = Color.White,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = song.artist,
                                color = Color.White.copy(alpha = 0.72f),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.clickable(onClick = onOpenArtist),
                            )
                            Spacer(Modifier.height(7.dp))
                            TruthfulQualityPill(
                                hazeState = hazeState,
                                reduceDynamicBlur = reduceDynamicBlur,
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (showLike) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .liquidGlass(
                                            shape = CircleShape,
                                            hazeState = hazeState,
                                            blurRadius = 22.dp,
                                            tintAlpha = 0.48f,
                                            borderAlpha = 0.28f,
                                            elevation = 6.dp,
                                            reduceDynamicBlur = reduceDynamicBlur,
                                        )
                                        .clickable {
                                            haptics.play(if (isLiked) Haptic.ToggleOff else Haptic.ToggleOn)
                                            onToggleLike()
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                        contentDescription = if (isLiked) "Remove favorite" else "Favorite",
                                        tint = if (isLiked) Color(0xFFFF5C77) else Color.White,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .liquidGlass(
                                        shape = CircleShape,
                                        hazeState = hazeState,
                                        blurRadius = 22.dp,
                                        tintAlpha = 0.48f,
                                        borderAlpha = 0.28f,
                                        elevation = 6.dp,
                                        reduceDynamicBlur = reduceDynamicBlur,
                                    )
                                    .clickable {
                                        haptics.play(Haptic.Tick)
                                        onOpenMenu()
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreHoriz,
                                    contentDescription = "More options",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                } else {
                    Spacer(Modifier.height(4.dp))
                }

                // Full-width interactive waveform progress scrubber (always consistent)
                WaveformScrubber(
                    trackKey = song.videoId,
                    position = position,
                    durationMs = durationMs,
                    isPlaying = isPlaying,
                    enabled = !controlsLocked,
                    onSeekFraction = onSeekFraction,
                    barCount = 58,
                    waveHeight = 36.dp,
                )

                // Transport row (Prev / Play-Pause / Next) + Horizontal Liquid Glass Volume Slider
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (!controlsLocked) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .liquidGlass(
                                    shape = CircleShape,
                                    hazeState = hazeState,
                                    blurRadius = 22.dp,
                                    tintAlpha = 0.44f,
                                    borderAlpha = 0.26f,
                                    elevation = 6.dp,
                                    reduceDynamicBlur = reduceDynamicBlur,
                                )
                                .clickable {
                                    haptics.play(Haptic.SkipPrevious)
                                    onPrevious()
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = Color.White, modifier = Modifier.size(22.dp))
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .scale(playScale)
                            .liquidGlassHighlight(
                                shape = CircleShape,
                                hazeState = hazeState,
                                accent = Color(0xFFE9EFFF),
                                reduceDynamicBlur = reduceDynamicBlur,
                            )
                            .clickable {
                                haptics.play(if (isPlaying) Haptic.Pause else Haptic.Resume)
                                onPlayPause()
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                        } else {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = Color.White,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    }

                    if (!controlsLocked) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .liquidGlass(
                                    shape = CircleShape,
                                    hazeState = hazeState,
                                    blurRadius = 22.dp,
                                    tintAlpha = 0.44f,
                                    borderAlpha = 0.26f,
                                    elevation = 6.dp,
                                    reduceDynamicBlur = reduceDynamicBlur,
                                )
                                .clickable {
                                    haptics.play(Haptic.SkipNext)
                                    onNext()
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = Color.White, modifier = Modifier.size(22.dp))
                        }
                    }

                    // Horizontal Liquid Glass volume slider capsule
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .liquidGlass(
                                shape = RoundedCornerShape(50),
                                hazeState = hazeState,
                                blurRadius = 22.dp,
                                tintAlpha = 0.42f,
                                borderAlpha = 0.24f,
                                elevation = 4.dp,
                                reduceDynamicBlur = reduceDynamicBlur,
                            )
                            .padding(horizontal = 10.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        val safeVol = volumeLevel.coerceIn(0f, 1f)
                        Icon(
                            imageVector = when {
                                safeVol <= 0.01f -> Icons.AutoMirrored.Rounded.VolumeMute
                                safeVol < 0.5f -> Icons.AutoMirrored.Rounded.VolumeDown
                                else -> Icons.AutoMirrored.Rounded.VolumeUp
                            },
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.80f),
                            modifier = Modifier.size(16.dp),
                        )
                        Slider(
                            value = safeVol,
                            onValueChange = onVolumeDrag,
                            onValueChangeFinished = onVolumeRelease,
                            colors = SliderDefaults.colors(
                                thumbColor = Color.White,
                                activeTrackColor = Color.White,
                                inactiveTrackColor = Color.White.copy(alpha = 0.22f),
                            ),
                            modifier = Modifier.weight(1f).height(28.dp),
                        )
                        Text(
                            text = "${(safeVol * 100).roundToInt()}%",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                // Bottom Dock: Audio Output Pill (left), Lyrics + Queue (right)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .liquidGlass(
                                shape = RoundedCornerShape(50),
                                hazeState = hazeState,
                                blurRadius = 22.dp,
                                tintAlpha = 0.44f,
                                borderAlpha = 0.24f,
                                elevation = 4.dp,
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
                            color = Color.White.copy(alpha = 0.90f),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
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
                                modifier = Modifier.size(19.dp),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(40.dp)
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
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
