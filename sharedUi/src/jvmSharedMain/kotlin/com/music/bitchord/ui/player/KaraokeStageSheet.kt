package com.music.bitchord.ui.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
 * Clean, Apple Music Sing-inspired Karaoke Mode built natively with Klyra's Liquid Glass.
 *
 * Designed for anyone to understand in 1 second:
 * - Huge synced lyrics with subtle countdown dots
 * - ONE clear "Singer's Voice" slider (Instrumental ↔ Full song)
 * - Plain-English Key control (Lower / Original / Higher)
 * - Optional pro controls (speed, lyric timing, 4-Stem status) tucked neatly inside "More"
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun KaraokeStageOverlay(
    song: Song,
    artworkModel: Any?,
    artworkUrl: String?,
    lyrics: List<LyricLine>,
    lyricsSubLines: List<LyricLine>?,
    lyricsSource: LyricsSource?,
    lyricsUnavailable: Boolean,
    lyricsPlayhead: LyricPlayhead,
    position: PlaybackPosition,
    durationMs: Long,
    isPlaying: Boolean,
    vocalLevel: Float,
    keyShiftSemitones: Int,
    playbackSpeed: Float,
    hazeState: HazeState?,
    reduceDynamicBlur: Boolean,
    reducedMotion: Boolean,
    onVocalLevelChange: (Float) -> Unit,
    onKeyShiftChange: (Int) -> Unit,
    onPlaybackSpeedChange: (Float) -> Unit,
    onSeekToLyric: (Long) -> Unit,
    onSeekFraction: (Float) -> Unit,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onOpenLyricOffset: () -> Unit,
    onOpenShareCard: () -> Unit,
    onDismiss: () -> Unit,
) {
    var showMore by remember { mutableStateOf(false) }
    val lyricMs = position.positionMs
    val activeIdx = remember(lyrics, lyricMs) {
        if (lyrics.isEmpty()) -1 else lastLineAtOrBefore(lyrics, lyricMs)
    }
    val nextStartMs = lyrics.getOrNull((activeIdx + 1).coerceAtLeast(0))?.timeMs
    val countdownDots = remember(lyricMs, activeIdx, nextStartMs) {
        if (nextStartMs == null) 0
        else {
            val delta = nextStartMs - lyricMs
            when {
                activeIdx < 0 && delta in 1..3000 -> ((3000 - delta) / 900).toInt().coerceIn(1, 3)
                else -> 0
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF07080D))) {
        AmbientArtworkBackground(
            imageUrl = artworkUrl,
            isPlaying = isPlaying,
            isForeground = true,
            reducedMotion = reducedMotion,
            darkness = 0.44f,
            animationIntensity = 0.8f,
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 20.dp),
        ) {
            // Clean minimal header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White.copy(alpha = 0.1f)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (artworkModel != null) {
                        AsyncImage(artworkModel, song.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    } else {
                        Icon(BitChordIcons.MusicNote, null, tint = Color.White.copy(alpha = 0.55f), modifier = Modifier.size(20.dp))
                    }
                }
                Column(Modifier.weight(1f)) {
                    Text(song.title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(song.artist, color = Color.White.copy(alpha = 0.68f), fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f))
                        .clickable(onClick = onOpenShareCard)
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Share", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0xFFFB4A62))
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(Icons.Rounded.Close, null, tint = Color.White, modifier = Modifier.size(14.dp))
                    Text("Done", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }

            // Countdown dots right before the first lyric
            AnimatedVisibility(visible = countdownDots > 0, enter = fadeIn(), exit = fadeOut()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 18.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(3) { idx ->
                        val lit = idx < countdownDots
                        val dotAlpha by animateFloatAsState(
                            targetValue = if (lit) 1f else 0.25f,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy),
                            label = "kdot",
                        )
                        Box(
                            Modifier
                                .padding(horizontal = 5.dp)
                                .size(10.dp)
                                .alpha(dotAlpha)
                                .clip(CircleShape)
                                .background(AltWarmGold),
                        )
                    }
                }
            }

            // Main lyrics stage (uses Klyra's real synced lyrics engine)
            Box(modifier = Modifier.fillMaxWidth().weight(1f).padding(vertical = 10.dp)) {
                AltLyricsContent(
                    trackKey = song.videoId,
                    lines = lyrics,
                    subLines = lyricsSubLines,
                    playhead = lyricsPlayhead,
                    looking = !lyricsUnavailable,
                    isPlaying = isPlaying && position.advancing,
                    lyricsSource = lyricsSource,
                    onSeekToLine = onSeekToLyric,
                    onOpenProviders = onOpenLyricOffset,
                    onClose = onDismiss,
                    hazeState = hazeState,
                    reduceDynamicBlur = reduceDynamicBlur,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            // Minimal Liquid Glass vocal bar (easy for everyone)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(
                        shape = RoundedCornerShape(24.dp),
                        hazeState = hazeState,
                        blurRadius = 26.dp,
                        tintAlpha = 0.56f,
                        borderAlpha = 0.26f,
                        elevation = 10.dp,
                        reduceDynamicBlur = reduceDynamicBlur,
                    )
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Singer's Voice", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = if (vocalLevel <= 0.15f) "Instrumental" else if (vocalLevel >= 0.85f) "Full song" else "Sing along",
                        color = AltWarmGold.copy(alpha = 0.9f),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Rounded.MicOff, "Less vocals", tint = Color.White.copy(alpha = 0.72f), modifier = Modifier.size(18.dp))
                    Slider(
                        value = vocalLevel.coerceIn(0f, 1f),
                        onValueChange = onVocalLevelChange,
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = Color(0xFFFB4A62),
                            inactiveTrackColor = Color.White.copy(alpha = 0.20f),
                        ),
                        modifier = Modifier.weight(1f).height(24.dp),
                    )
                    Icon(Icons.Rounded.Mic, "Full song", tint = Color.White.copy(alpha = 0.88f), modifier = Modifier.size(18.dp))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    KeyPill("Lower", keyShiftSemitones < 0) { onKeyShiftChange((keyShiftSemitones - 1).coerceAtLeast(-6)) }
                    KeyPill(
                        if (keyShiftSemitones == 0) "Original" else if (keyShiftSemitones > 0) "Key +$keyShiftSemitones" else "Key $keyShiftSemitones",
                        keyShiftSemitones == 0,
                    ) { onKeyShiftChange(0) }
                    KeyPill("Higher", keyShiftSemitones > 0) { onKeyShiftChange((keyShiftSemitones + 1).coerceAtMost(6)) }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.12f))
                            .clickable { showMore = true }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(Icons.Rounded.Tune, null, tint = Color.White, modifier = Modifier.size(14.dp))
                        Text("More", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Simple playback row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                Box(Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onPrevious), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.SkipPrevious, "Previous", tint = Color.White, modifier = Modifier.size(28.dp))
                }
                Box(
                    Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .clickable(onClick = onPlayPause),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        if (isPlaying) "Pause" else "Play",
                        tint = Color(0xFF0E0F14),
                        modifier = Modifier.size(30.dp),
                    )
                }
                Box(Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onNext), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.SkipNext, "Next", tint = Color.White, modifier = Modifier.size(28.dp))
                }
            }
        }
    }

    if (showMore) {
        ModalBottomSheet(
            onDismissRequest = { showMore = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color(0xFF14151C),
            contentColor = Color.White,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp).padding(bottom = 26.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text("Karaoke Options", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Song speed", fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
                        Text("${"%.2f".format(playbackSpeed)}×", fontSize = 12.5.sp, color = Color.White.copy(alpha = 0.65f))
                    }
                    Slider(
                        value = playbackSpeed.coerceIn(0.7f, 1.3f),
                        onValueChange = onPlaybackSpeedChange,
                        valueRange = 0.7f..1.3f,
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .clickable {
                            showMore = false
                            onOpenLyricOffset()
                        }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Lyric timing adjust", fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
                    Text("Open ›", color = AltWarmGold, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.06f))
                        .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Cleaner voice removal (4-Stem)", fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
                        Text("Optional on-demand download to keep app size light.", color = Color.White.copy(alpha = 0.6f), fontSize = 11.5.sp)
                    }
                    Spacer(Modifier.width(10.dp))
                    Text("Coming soon", color = Color.White.copy(alpha = 0.55f), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.KeyPill(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(12.dp))
            .background(if (active) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.08f))
            .border(1.dp, if (active) Color.White.copy(alpha = 0.35f) else Color.Transparent, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}
