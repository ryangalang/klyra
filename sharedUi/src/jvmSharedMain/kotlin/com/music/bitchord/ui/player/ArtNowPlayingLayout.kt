package com.music.bitchord.ui.player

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
 * Full-bleed album artwork dissolving seamlessly into an animated ambient
 * gradient, track metadata & single-line synchronized lyric preview, compact
 * interactive waveform scrubber on the left, glowing Play/Pause + rotary volume
 * ring + orbital arc controls in the right-thumb zone, and Liquid Glass bottom dock.
 */
@Composable
fun ArtNowPlayingLayout(
    song: Song,
    artworkModel: Any?,
    artworkUrl: String?,
    sourceCaption: String,
    audioOutputLabel: String,
    lyrics: List<LyricLine>?,
    lyricsOffsetMs: Int,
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
    onOpenMenu: () -> Unit,
    onSeekFraction: (Float) -> Unit,
    onVolumeDrag: (Float) -> Unit,
    onVolumeRelease: () -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenQueue: () -> Unit,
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

    Box(modifier = modifier.fillMaxSize().background(Color(0xFF08090D))) {
        // Source subtree blurred by the Liquid Glass buttons & pills
        Box(modifier = Modifier.fillMaxSize().hazeSource(hazeState)) {
            AmbientArtworkBackground(
                imageUrl = artworkUrl,
                isPlaying = isPlaying,
                isForeground = isForeground,
                reducedMotion = reducedMotion,
                darkness = 0.38f,
                animationIntensity = animationIntensity,
            )

            // Full-bleed album artwork across the upper ~68% dissolving downward
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxSize(0.70f),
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
                            0.00f to Color.Black.copy(alpha = 0.42f),
                            0.14f to Color.Transparent,
                            0.42f to Color.Transparent,
                            0.60f to Color(0xFF0A0C12).copy(alpha = 0.72f),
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
            // Clean minimal drag handle & "Playing from [Source]" (no top switcher)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenPlaybackOrigin)
                    .padding(top = 8.dp, bottom = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .width(38.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.45f)),
                )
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

            Spacer(Modifier.weight(1f))

            // Track title & artist
            Column(modifier = Modifier.fillMaxWidth().padding(end = 8.dp)) {
                Text(
                    text = song.title,
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = song.artist,
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable(onClick = onOpenArtist),
                )
            }

            Spacer(Modifier.height(10.dp))

            // Lower split zone: lyric preview + compact waveform (left) & Orbital Thumb Hub (right)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(
                    modifier = Modifier.weight(1f).padding(bottom = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    // Single-line synchronized lyric preview -> opens full Klyra lyrics view
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                haptics.play(Haptic.Tick)
                                onOpenLyrics()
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

                    // Compact interactive waveform progress scrubber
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

                // Right-thumb orbital Play/Pause, rotary volume ring & orbital arc buttons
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

            Spacer(Modifier.height(14.dp))

            // Bottom Dock: Lyrics (left), Audio Output Pill (center), Queue (right)
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .liquidGlass(
                            shape = CircleShape,
                            hazeState = hazeState,
                            blurRadius = 22.dp,
                            tintAlpha = 0.42f,
                            borderAlpha = 0.24f,
                            elevation = 4.dp,
                            reduceDynamicBlur = reduceDynamicBlur,
                        )
                        .clickable {
                            haptics.play(Haptic.Tick)
                            onOpenLyrics()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChatBubbleOutline,
                        contentDescription = "Lyrics",
                        tint = Color.White.copy(alpha = 0.88f),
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
                        .liquidGlass(
                            shape = CircleShape,
                            hazeState = hazeState,
                            blurRadius = 22.dp,
                            tintAlpha = 0.42f,
                            borderAlpha = 0.24f,
                            elevation = 4.dp,
                            reduceDynamicBlur = reduceDynamicBlur,
                        )
                        .clickable {
                            haptics.play(Haptic.Tick)
                            onOpenQueue()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                        contentDescription = "Queue",
                        tint = Color.White.copy(alpha = 0.88f),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}
