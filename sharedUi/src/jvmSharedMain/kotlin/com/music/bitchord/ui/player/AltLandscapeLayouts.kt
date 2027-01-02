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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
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
import com.music.bitchord.ui.icons.BitChordIcons
import dev.chrisbanes.haze.HazeState

/**
 * Wide / landscape presentation for Art Mode – Orbital Thumb Hub.
 * Left column: large artwork sleeve + source caption + bottom dock.
 * Right column: track info, waveform scrubber, Orbital Hub OR inline Lyrics / Queue.
 */
@Composable
internal fun ArtLandscapeBody(
    song: Song,
    artworkModel: Any?,
    sourceCaption: String,
    audioOutputLabel: String,
    activeLyricLine: String?,
    lyrics: List<LyricLine>,
    lyricsSubLines: List<LyricLine>?,
    lyricsSource: LyricsSource?,
    lyricsUnavailable: Boolean,
    lyricsPlayhead: LyricPlayhead,
    queue: List<Song>,
    queueIndex: Int,
    subView: Int,
    repeatMode: Int,
    shuffleEnabled: Boolean,
    autoplayEnabled: Boolean,
    position: PlaybackPosition,
    durationMs: Long,
    progressFraction: Float,
    isPlaying: Boolean,
    isLoading: Boolean,
    isLiked: Boolean,
    showLike: Boolean,
    controlsLocked: Boolean,
    volumeLevel: Float,
    hazeState: HazeState?,
    reduceDynamicBlur: Boolean,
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
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 1180.dp)
            .padding(horizontal = 36.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(38.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Left column: artwork sleeve + dock
        Column(
            modifier = Modifier.weight(0.95f).fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = sourceCaption,
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.clickable(onClick = onOpenPlaybackOrigin).padding(bottom = 12.dp),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.86f)
                    .aspectRatio(1f)
                    .shadow(24.dp, RoundedCornerShape(18.dp), clip = false)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.White.copy(alpha = 0.08f)),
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
                    Icon(BitChordIcons.MusicNote, null, tint = Color.White.copy(alpha = 0.35f), modifier = Modifier.size(72.dp))
                }
            }
            Spacer(Modifier.height(18.dp))
            AltDockRow(
                audioOutputLabel = audioOutputLabel,
                lyricsOpen = subView == 1,
                queueOpen = subView == 2,
                hazeState = hazeState,
                reduceDynamicBlur = reduceDynamicBlur,
                onToggleLyrics = onToggleLyrics,
                onToggleQueue = onToggleQueue,
                onOpenAudioOutput = onOpenAudioOutput,
                modifier = Modifier.fillMaxWidth(0.86f),
            )
        }

        // Right column: Main Orbital Hub OR Lyrics OR Queue
        AnimatedContent(
            targetState = subView,
            transitionSpec = {
                fadeIn(tween(240, easing = FastOutSlowInEasing)) togetherWith
                    fadeOut(tween(160, easing = FastOutSlowInEasing))
            },
            label = "art-landscape-pane",
            modifier = Modifier.weight(1.05f).fillMaxHeight(),
        ) { mode ->
            when (mode) {
                1 -> AltLyricsContent(
                    trackKey = song.videoId,
                    lines = lyrics,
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
                    modifier = Modifier.fillMaxSize().padding(vertical = 8.dp),
                )
                2 -> AltQueueContent(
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
                    modifier = Modifier.fillMaxSize().padding(vertical = 8.dp),
                )
                else -> Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = song.title,
                                color = Color.White,
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = song.artist,
                                color = Color.White.copy(alpha = 0.68f),
                                fontSize = 15.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.clickable(onClick = onOpenArtist),
                            )
                        }
                        if (showLike) {
                            Box(
                                Modifier.size(40.dp).clip(CircleShape).clickable(onClick = onToggleLike),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    "Like",
                                    tint = if (isLiked) Color(0xFFFB4A62) else Color.White.copy(alpha = 0.8f),
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                        Box(
                            Modifier.size(40.dp).clip(CircleShape).clickable(onClick = onOpenMenu),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.MoreHoriz, "More", tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(22.dp))
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    TruthfulQualityPill(hazeState = hazeState, reduceDynamicBlur = reduceDynamicBlur)

                    if (!activeLyricLine.isNullOrBlank()) {
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = activeLyricLine,
                            color = AltWarmGold.copy(alpha = 0.92f),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.clickable(onClick = onToggleLyrics),
                        )
                    }

                    Spacer(Modifier.height(18.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            WaveformScrubber(
                                trackKey = song.videoId,
                                position = position,
                                durationMs = durationMs,
                                isPlaying = isPlaying,
                                enabled = !controlsLocked && durationMs > 0L,
                                onSeekFraction = onSeekFraction,
                            )
                            AltCompactModeRow(
                                shuffleEnabled = shuffleEnabled,
                                repeatMode = repeatMode,
                                autoplayEnabled = autoplayEnabled,
                                onToggleShuffle = onToggleShuffle,
                                onCycleRepeat = onCycleRepeat,
                                onToggleAutoplay = onToggleAutoplay,
                            )
                        }
                        OrbitalThumbHub(
                            isPlaying = isPlaying,
                            isLoading = isLoading,
                            isLiked = isLiked,
                            showLike = false,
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
                }
            }
        }
    }
}

/**
 * Wide / landscape presentation for Giant Moon Vinyl Mode.
 * Left column: oversized spinning vinyl + brushed-silver tonearm + bottom dock.
 * Right column: synced lyrics snippet, track credits, quality pill, waveform scrubber, transport & volume.
 */
@Composable
internal fun GiantMoonVinylLandscapeBody(
    song: Song,
    artworkModel: Any?,
    sourceCaption: String,
    audioOutputLabel: String,
    activeLine: String?,
    nextLine: String?,
    lyrics: List<LyricLine>,
    lyricsSubLines: List<LyricLine>?,
    lyricsSource: LyricsSource?,
    lyricsUnavailable: Boolean,
    lyricsPlayhead: LyricPlayhead,
    queue: List<Song>,
    queueIndex: Int,
    subView: Int,
    repeatMode: Int,
    shuffleEnabled: Boolean,
    autoplayEnabled: Boolean,
    position: PlaybackPosition,
    durationMs: Long,
    progressFraction: Float,
    isPlaying: Boolean,
    isLoading: Boolean,
    isLiked: Boolean,
    showLike: Boolean,
    controlsLocked: Boolean,
    volumeLevel: Float,
    isForeground: Boolean,
    reducedMotion: Boolean,
    animationIntensity: Float,
    hazeState: HazeState?,
    reduceDynamicBlur: Boolean,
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
    onCloseSubViews: () -> Unit = {},
    onOpenAudioOutput: () -> Unit,
    onOpenPlaybackOrigin: () -> Unit,
    onOpenArtist: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 1220.dp)
            .padding(end = 36.dp, top = 12.dp, bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(24.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Left column: Giant Vinyl + Tonearm + Dock
        Column(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = sourceCaption,
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.clickable(onClick = onOpenPlaybackOrigin).padding(start = 24.dp, bottom = 8.dp),
            )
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
                modifier = Modifier.fillMaxWidth().weight(1f),
            )
            AltDockRow(
                audioOutputLabel = audioOutputLabel,
                lyricsOpen = subView == 1,
                queueOpen = subView == 2,
                hazeState = hazeState,
                reduceDynamicBlur = reduceDynamicBlur,
                onToggleLyrics = onToggleLyrics,
                onToggleQueue = onToggleQueue,
                onOpenAudioOutput = onOpenAudioOutput,
                modifier = Modifier.fillMaxWidth().padding(start = 28.dp, top = 10.dp),
            )
        }

        // Right column: Controls / Lyrics / Queue
        AnimatedContent(
            targetState = subView,
            transitionSpec = {
                fadeIn(tween(240, easing = FastOutSlowInEasing)) togetherWith
                    fadeOut(tween(160, easing = FastOutSlowInEasing))
            },
            label = "vinyl-landscape-pane",
            modifier = Modifier.weight(1f).fillMaxHeight(),
        ) { mode ->
            when (mode) {
                1 -> AltLyricsContent(
                    trackKey = song.videoId,
                    lines = lyrics,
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
                    modifier = Modifier.fillMaxSize().padding(vertical = 8.dp),
                )
                2 -> AltQueueContent(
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
                    modifier = Modifier.fillMaxSize().padding(vertical = 8.dp),
                )
                else -> Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                ) {
                    if (!activeLine.isNullOrBlank()) {
                        Column(
                            modifier = Modifier.clickable(onClick = onToggleLyrics).padding(bottom = 18.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(activeLine, color = AltWarmGold, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            if (!nextLine.isNullOrBlank()) {
                                Text(nextLine, color = Color.White.copy(alpha = 0.48f), fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(song.title, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                song.artist,
                                color = Color.White.copy(alpha = 0.68f),
                                fontSize = 15.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.clickable(onClick = onOpenArtist),
                            )
                        }
                        if (showLike) {
                            Box(
                                Modifier.size(40.dp).clip(CircleShape).clickable(onClick = onToggleLike),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    "Like",
                                    tint = if (isLiked) Color(0xFFFB4A62) else Color.White.copy(alpha = 0.8f),
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                        Box(
                            Modifier.size(40.dp).clip(CircleShape).clickable(onClick = onOpenMenu),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.MoreHoriz, "More", tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(22.dp))
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    TruthfulQualityPill(hazeState = hazeState, reduceDynamicBlur = reduceDynamicBlur)
                    Spacer(Modifier.height(18.dp))

                    WaveformScrubber(
                        trackKey = song.videoId,
                        position = position,
                        durationMs = durationMs,
                        isPlaying = isPlaying,
                        enabled = !controlsLocked && durationMs > 0L,
                        onSeekFraction = onSeekFraction,
                    )

                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(Modifier.size(40.dp).clip(CircleShape).clickable(enabled = !controlsLocked, onClick = onPrevious), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.SkipPrevious, "Previous", tint = Color.White, modifier = Modifier.size(28.dp))
                        }
                        Box(
                            Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.94f))
                                .clickable(enabled = !controlsLocked, onClick = onPlayPause),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isLoading) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp, color = Color(0xFF101016))
                            else Icon(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, if (isPlaying) "Pause" else "Play", tint = Color(0xFF101016), modifier = Modifier.size(30.dp))
                        }
                        Box(Modifier.size(40.dp).clip(CircleShape).clickable(enabled = !controlsLocked, onClick = onNext), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.SkipNext, "Next", tint = Color.White, modifier = Modifier.size(28.dp))
                        }
                        Spacer(Modifier.width(8.dp))
                        Icon(Icons.Rounded.VolumeUp, "Volume", tint = Color.White.copy(alpha = 0.72f), modifier = Modifier.size(18.dp))
                        Slider(
                            value = volumeLevel.coerceIn(0f, 1f),
                            onValueChange = onVolumeDrag,
                            onValueChangeFinished = onVolumeRelease,
                            colors = SliderDefaults.colors(
                                thumbColor = Color.White,
                                activeTrackColor = Color.White,
                                inactiveTrackColor = Color.White.copy(alpha = 0.22f),
                            ),
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    AltCompactModeRow(
                        shuffleEnabled = shuffleEnabled,
                        repeatMode = repeatMode,
                        autoplayEnabled = autoplayEnabled,
                        onToggleShuffle = onToggleShuffle,
                        onCycleRepeat = onCycleRepeat,
                        onToggleAutoplay = onToggleAutoplay,
                    )
                }
            }
        }
    }
}

@Composable
private fun AltCompactModeRow(
    shuffleEnabled: Boolean,
    repeatMode: Int,
    autoplayEnabled: Boolean,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleAutoplay: () -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        ModeChip(Icons.Rounded.Shuffle, "Shuffle", shuffleEnabled, onToggleShuffle)
        ModeChip(
            if (repeatMode == RepeatModes.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
            "Repeat",
            repeatMode != RepeatModes.OFF,
            onCycleRepeat,
        )
        ModeChip(Icons.Rounded.AllInclusive, "Autoplay", autoplayEnabled, onToggleAutoplay)
    }
}

@Composable
private fun ModeChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (active) Color.White else Color.White.copy(alpha = 0.12f))
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(icon, label, tint = if (active) Color(0xFF0E1016) else Color.White.copy(alpha = 0.8f), modifier = Modifier.size(14.dp))
        Text(label, color = if (active) Color(0xFF0E1016) else Color.White.copy(alpha = 0.8f), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun AltDockRow(
    audioOutputLabel: String,
    lyricsOpen: Boolean,
    queueOpen: Boolean,
    hazeState: HazeState?,
    reduceDynamicBlur: Boolean,
    onToggleLyrics: () -> Unit,
    onToggleQueue: () -> Unit,
    onOpenAudioOutput: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .liquidGlass(
                    shape = CircleShape,
                    hazeState = hazeState,
                    blurRadius = 18.dp,
                    tintAlpha = if (lyricsOpen) 0.70f else 0.40f,
                    borderAlpha = if (lyricsOpen) 0.55f else 0.22f,
                    reduceDynamicBlur = reduceDynamicBlur,
                )
                .clickable(onClick = onToggleLyrics),
            contentAlignment = Alignment.Center,
        ) {
            Icon(BitChordIcons.Lyrics, "Lyrics", tint = if (lyricsOpen) AltWarmGold else Color.White.copy(alpha = 0.85f), modifier = Modifier.size(18.dp))
        }
        Box(
            modifier = Modifier
                .liquidGlass(
                    shape = RoundedCornerShape(50),
                    hazeState = hazeState,
                    blurRadius = 18.dp,
                    tintAlpha = 0.44f,
                    borderAlpha = 0.24f,
                    reduceDynamicBlur = reduceDynamicBlur,
                )
                .clickable(onClick = onOpenAudioOutput)
                .padding(horizontal = 16.dp, vertical = 9.dp),
        ) {
            Text(audioOutputLabel, color = Color.White.copy(alpha = 0.90f), fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Box(
            modifier = Modifier
                .size(40.dp)
                .liquidGlass(
                    shape = CircleShape,
                    hazeState = hazeState,
                    blurRadius = 18.dp,
                    tintAlpha = if (queueOpen) 0.70f else 0.40f,
                    borderAlpha = if (queueOpen) 0.55f else 0.22f,
                    reduceDynamicBlur = reduceDynamicBlur,
                )
                .clickable(onClick = onToggleQueue),
            contentAlignment = Alignment.Center,
        ) {
            Icon(BitChordIcons.Queue, "Queue", tint = if (queueOpen) AltWarmGold else Color.White.copy(alpha = 0.85f), modifier = Modifier.size(18.dp))
        }
    }
}
