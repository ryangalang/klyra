package com.music.bitchord.ui.player

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.music.bitchord.data.NerdStats
import com.music.bitchord.data.lyrics.LyricLine
import com.music.bitchord.data.lyrics.LyricsSource
import com.music.bitchord.data.model.Song
import com.music.bitchord.ui.haptics.Haptic
import com.music.bitchord.ui.haptics.rememberHaptics
import com.music.bitchord.ui.icons.BitChordIcons
import dev.chrisbanes.haze.HazeState
import kotlin.math.PI
import kotlin.math.sin

internal val AltWarmGold = Color(0xFFF5C97B)

/**
 * Interlocking dual sine-wave glyph matching the Hi-Res Lossless / Lossless indicator.
 */
@Composable
internal fun LosslessWaveGlyph(
    tint: Color,
    modifier: Modifier = Modifier.size(width = 16.dp, height = 10.dp),
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cy = h / 2f
        val amp = h * 0.36f
        val stroke = Stroke(width = 1.35.dp.toPx(), cap = StrokeCap.Round)

        val wave1 = Path()
        val wave2 = Path()
        val steps = 28
        for (i in 0..steps) {
            val t = i.toFloat() / steps
            val x = t * w
            val y1 = cy - sin(t * 2.0 * PI).toFloat() * amp
            val y2 = cy + sin(t * 2.0 * PI).toFloat() * amp
            if (i == 0) {
                wave1.moveTo(x, y1)
                wave2.moveTo(x, y2)
            } else {
                wave1.lineTo(x, y1)
                wave2.lineTo(x, y2)
            }
        }
        drawPath(wave2, color = tint.copy(alpha = tint.alpha * 0.55f), style = stroke)
        drawPath(wave1, color = tint, style = stroke)
    }
}

/**
 * Truthful audio-quality badge strictly derived from measured [NerdStats.current].
 * Shows the animated wave glyph + shimmering "Hi-Res Lossless" / "Lossless" only
 * when the decoder is genuinely fed a lossless stream.
 */
@Composable
internal fun TruthfulQualityPill(
    hazeState: HazeState?,
    reduceDynamicBlur: Boolean,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val stats by NerdStats.current.collectAsStateWithLifecycle()
    val snapshot = stats ?: return
    val text = remember(snapshot) { formatAltQualityLabel(snapshot) } ?: return
    val isLossless = snapshot.isLossless

    val shimmerProgress = if (isLossless) {
        val transition = rememberInfiniteTransition(label = "alt-lossless-shimmer")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "alt-lossless-progress",
        )
    } else {
        null
    }

    val baseTint = if (isLossless) AltWarmGold else Color.White.copy(alpha = 0.85f)
    val baseStops = remember(baseTint) {
        arrayOf(0f to baseTint.copy(alpha = 0.72f), 0.5f to Color.White, 1f to baseTint.copy(alpha = 0.72f))
    }

    Row(
        modifier = modifier
            .liquidGlass(
                shape = RoundedCornerShape(50),
                hazeState = hazeState,
                blurRadius = 18.dp,
                tintAlpha = if (isLossless) 0.50f else 0.42f,
                borderAlpha = if (isLossless) 0.36f else 0.22f,
                elevation = 0.dp,
                reduceDynamicBlur = reduceDynamicBlur,
            )
            .padding(horizontal = if (compact) 8.dp else 10.dp, vertical = if (compact) 2.5.dp else 3.5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (isLossless) {
            LosslessWaveGlyph(tint = baseTint)
        }
        Text(
            text = text,
            color = baseTint,
            fontSize = if (compact) 10.sp else 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = if (shimmerProgress != null) {
                Modifier
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        val w = size.width
                        val band = w * 0.6f
                        val center = -band + shimmerProgress.value * (w + 2 * band)
                        drawRect(
                            brush = Brush.linearGradient(
                                colorStops = baseStops,
                                start = Offset(center - band, 0f),
                                end = Offset(center + band, 0f),
                            ),
                            blendMode = BlendMode.SrcIn,
                        )
                    }
            } else {
                Modifier
            },
        )
    }
}

private fun formatAltQualityLabel(stats: NerdStats.Snapshot): String? {
    if (stats.isLossless) {
        val tier = if (stats.isHiRes) "Hi-Res Lossless" else "Lossless"
        val sr = stats.sampleRateHz?.let { "${it / 1000.0}".trimEnd('0').trimEnd('.') + " kHz" }
        val bd = stats.bitDepth?.let { "$it-bit" }
        val spec = listOfNotNull(bd, sr).joinToString("/")
        return if (spec.isNotBlank()) "$tier · $spec" else tier
    }
    if (stats.isDolbyAtmos) return "Dolby Atmos"
    val codec = stats.mimeType
        ?.substringAfterLast('/')
        ?.substringBefore(';')
        ?.uppercase()
        ?.takeIf { it.isNotBlank() }
    val kbps = stats.bitrateKbps?.takeIf { it > 0 }?.let { "$it kbps" }
    return listOfNotNull(codec, kbps).joinToString(" · ").takeIf { it.isNotBlank() }
}

/**
 * Compact track header displayed inside Art Mode / Giant Moon Vinyl Mode while
 * Queue or Lyrics is open — keeps the layout visually consistent and gives a
 * one-tap return back to the main artwork or vinyl view.
 */
@Composable
internal fun AltMiniTrackHeader(
    song: Song,
    artworkModel: Any?,
    isLiked: Boolean,
    showLike: Boolean,
    hazeState: HazeState?,
    reduceDynamicBlur: Boolean,
    onBackToHero: () -> Unit,
    onToggleLike: () -> Unit,
    onOpenMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberHaptics()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color.White.copy(alpha = 0.10f))
                .clickable {
                    haptics.play(Haptic.Tick)
                    onBackToHero()
                },
            contentAlignment = Alignment.Center,
        ) {
            if (artworkModel != null) {
                AsyncImage(
                    model = artworkModel,
                    contentDescription = "Return to player",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Icon(BitChordIcons.MusicNote, contentDescription = null, tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(22.dp))
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .clickable {
                    haptics.play(Haptic.Tick)
                    onBackToHero()
                },
        ) {
            Text(
                text = song.title,
                color = Color.White,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = song.artist,
                color = Color.White.copy(alpha = 0.68f),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (showLike) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .liquidGlass(
                        shape = CircleShape,
                        hazeState = hazeState,
                        blurRadius = 20.dp,
                        tintAlpha = 0.44f,
                        borderAlpha = 0.24f,
                        elevation = 0.dp,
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
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        Box(
            modifier = Modifier
                .size(36.dp)
                .liquidGlass(
                    shape = CircleShape,
                    hazeState = hazeState,
                    blurRadius = 20.dp,
                    tintAlpha = 0.44f,
                    borderAlpha = 0.24f,
                    elevation = 0.dp,
                    reduceDynamicBlur = reduceDynamicBlur,
                )
                .clickable {
                    haptics.play(Haptic.Tick)
                    onOpenMenu()
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.MoreHoriz, contentDescription = "More options", tint = Color.White, modifier = Modifier.size(18.dp))
        }
    }
}

/**
 * Mode-consistent Liquid Glass Queue panel with Shuffle / Repeat / Autoplay pills.
 */
@Composable
internal fun AltQueueContent(
    queue: List<Song>,
    queueIndex: Int,
    repeatMode: Int,
    shuffleEnabled: Boolean,
    autoplayEnabled: Boolean,
    controlsLocked: Boolean,
    hazeState: HazeState?,
    reduceDynamicBlur: Boolean,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleAutoplay: () -> Unit,
    onJumpTo: (Int) -> Unit,
    onRemoveFromQueue: (Int) -> Unit,
    onMoveInQueue: (Int, Int) -> Unit,
    onClearQueue: () -> Unit,
    onQueueDragActiveChange: (Boolean) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberHaptics()
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Up Next",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                AltTogglePill(
                    active = shuffleEnabled,
                    enabled = !controlsLocked,
                    hazeState = hazeState,
                    reduceDynamicBlur = reduceDynamicBlur,
                    onClick = { haptics.play(Haptic.Tick); onToggleShuffle() },
                ) {
                    Icon(Icons.Rounded.Shuffle, contentDescription = "Shuffle", tint = it, modifier = Modifier.size(16.dp))
                }
                AltTogglePill(
                    active = repeatMode != RepeatModes.OFF,
                    enabled = !controlsLocked,
                    hazeState = hazeState,
                    reduceDynamicBlur = reduceDynamicBlur,
                    onClick = { haptics.play(Haptic.Tick); onCycleRepeat() },
                ) {
                    Icon(
                        imageVector = if (repeatMode == RepeatModes.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        contentDescription = "Repeat",
                        tint = it,
                        modifier = Modifier.size(16.dp),
                    )
                }
                AltTogglePill(
                    active = autoplayEnabled,
                    enabled = !controlsLocked,
                    hazeState = hazeState,
                    reduceDynamicBlur = reduceDynamicBlur,
                    onClick = { haptics.play(Haptic.Tick); onToggleAutoplay() },
                ) {
                    Icon(Icons.Rounded.AllInclusive, contentDescription = "Autoplay", tint = it, modifier = Modifier.size(16.dp))
                }
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .liquidGlass(
                            shape = CircleShape,
                            hazeState = hazeState,
                            blurRadius = 18.dp,
                            tintAlpha = 0.42f,
                            borderAlpha = 0.24f,
                            elevation = 0.dp,
                            reduceDynamicBlur = reduceDynamicBlur,
                        )
                        .clickable { haptics.play(Haptic.Tick); onClose() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close queue", tint = Color.White, modifier = Modifier.size(16.dp))
                }
            }
        }

        InlineQueue(
            queue = queue,
            currentIndex = queueIndex,
            autoplayEnabled = autoplayEnabled,
            controlsLocked = controlsLocked,
            onJumpTo = onJumpTo,
            onRemove = onRemoveFromQueue,
            onMove = onMoveInQueue,
            onClear = onClearQueue,
            onDragActiveChange = onQueueDragActiveChange,
            modifier = Modifier.fillMaxWidth().weight(1f),
        )
    }
}

@Composable
private fun AltTogglePill(
    active: Boolean,
    enabled: Boolean,
    hazeState: HazeState?,
    reduceDynamicBlur: Boolean,
    onClick: () -> Unit,
    content: @Composable (Color) -> Unit,
) {
    val tint = when {
        !enabled -> Color.White.copy(alpha = 0.30f)
        active -> Color(0xFF0E1016)
        else -> Color.White.copy(alpha = 0.85f)
    }
    Box(
        modifier = Modifier
            .size(32.dp)
            .then(
                if (active) {
                    Modifier.clip(CircleShape).background(Color.White)
                } else {
                    Modifier.liquidGlass(
                        shape = CircleShape,
                        hazeState = hazeState,
                        blurRadius = 18.dp,
                        tintAlpha = 0.40f,
                        borderAlpha = 0.22f,
                        elevation = 0.dp,
                        reduceDynamicBlur = reduceDynamicBlur,
                    )
                },
            )
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content(tint)
    }
}

/**
 * Mode-consistent Lyrics view wrapping the real Klyra [LyricsPanel] (word-by-word
 * highlighting, tap-to-seek, translation sub-lines, provider attribution).
 */
@Composable
internal fun AltLyricsContent(
    trackKey: String,
    lines: List<LyricLine>,
    subLines: List<LyricLine>?,
    playhead: LyricPlayhead,
    looking: Boolean,
    isPlaying: Boolean,
    lyricsSource: LyricsSource?,
    onSeekToLine: (Long) -> Unit,
    onOpenProviders: () -> Unit,
    onClose: () -> Unit,
    hazeState: HazeState?,
    reduceDynamicBlur: Boolean,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberHaptics()
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = lyricsSource?.label?.let { "Lyrics · $it" } ?: "Lyrics",
                color = Color.White.copy(alpha = 0.82f),
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                textDecoration = if (lyricsSource != null) TextDecoration.Underline else TextDecoration.None,
                modifier = Modifier.clickable(onClick = onOpenProviders),
            )
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .liquidGlass(
                        shape = CircleShape,
                        hazeState = hazeState,
                        blurRadius = 18.dp,
                        tintAlpha = 0.42f,
                        borderAlpha = 0.24f,
                        elevation = 0.dp,
                        reduceDynamicBlur = reduceDynamicBlur,
                    )
                    .clickable { haptics.play(Haptic.Tick); onClose() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Close lyrics", tint = Color.White, modifier = Modifier.size(16.dp))
            }
        }

        LyricsPanel(
            lines = lines,
            subLines = subLines,
            trackKey = trackKey,
            playhead = playhead,
            looking = looking,
            isPlaying = isPlaying,
            active = true,
            onSeekToLine = onSeekToLine,
            controlsOpen = true,
            onRevealControls = {},
            onHideControls = {},
            modifier = Modifier.fillMaxWidth().weight(1f),
        )
    }
}
