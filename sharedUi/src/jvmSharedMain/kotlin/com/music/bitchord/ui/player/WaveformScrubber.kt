package com.music.bitchord.ui.player

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.bitchord.playback.PlaybackPosition
import com.music.bitchord.ui.haptics.Haptic
import com.music.bitchord.ui.haptics.rememberHaptics
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Interactive vertical-bar waveform progress scrubber shared by Art Mode and
 * Giant Moon Vinyl Mode.
 *
 * The playhead is sampled inside the Canvas draw phase so playback progress
 * updates smoothly without recomposing the parent layout.
 */
@Composable
fun WaveformScrubber(
    trackKey: String,
    position: PlaybackPosition,
    durationMs: Long,
    isPlaying: Boolean,
    enabled: Boolean,
    onSeekFraction: (Float) -> Unit,
    modifier: Modifier = Modifier,
    barCount: Int = 52,
    waveHeight: Dp = 36.dp,
    playedColor: Color = Color.White,
    unplayedColor: Color = Color.White.copy(alpha = 0.28f),
) {
    val haptics = rememberHaptics()
    val bars = remember(trackKey, barCount) { generateWaveformBars(trackKey, barCount) }
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    var displayedPositionMs by remember { mutableFloatStateOf(position.positionMs.toFloat()) }

    // Light 250ms ticker ONLY for the elapsed/remaining time text + smooth bar redraw.
    LaunchedEffect(position, isPlaying, dragging, durationMs) {
        if (!dragging) displayedPositionMs = position.positionMs.toFloat()
        while (isActive && isPlaying && !dragging) {
            delay(250L)
            displayedPositionMs = position.positionMs.toFloat()
        }
    }

    val safeDuration = durationMs.coerceAtLeast(1L)
    val effectiveMs = if (dragging) (dragFraction * safeDuration) else displayedPositionMs
    val elapsedMs = effectiveMs.toLong().coerceIn(0L, safeDuration)
    val remainingMs = (safeDuration - elapsedMs).coerceAtLeast(0L)

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(waveHeight)
                .then(
                    if (enabled) {
                        Modifier
                            .pointerInput(trackKey, enabled) {
                                detectTapGestures { offset ->
                                    val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    haptics.play(Haptic.Tick)
                                    onSeekFraction(frac)
                                }
                            }
                            .pointerInput(trackKey, enabled) {
                                detectHorizontalDragGestures(
                                    onDragStart = { offset ->
                                        dragging = true
                                        dragFraction = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                        haptics.play(Haptic.Tick)
                                    },
                                    onHorizontalDrag = { change, _ ->
                                        change.consume()
                                        dragFraction = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    },
                                    onDragEnd = {
                                        dragging = false
                                        onSeekFraction(dragFraction)
                                    },
                                    onDragCancel = { dragging = false },
                                )
                            }
                    } else {
                        Modifier
                    },
                ),
        ) {
            val fraction = if (dragging) {
                dragFraction
            } else if (durationMs > 0L) {
                (displayedPositionMs / durationMs.toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            }

            val totalW = size.width
            val totalH = size.height
            val slotW = totalW / bars.size
            val barW = (slotW * 0.56f).coerceIn(1.8.dp.toPx(), 4.dp.toPx())
            val radius = CornerRadius(barW / 2f, barW / 2f)
            val headX = totalW * fraction

            for (i in bars.indices) {
                val centerX = i * slotW + slotW / 2f
                val normalized = i.toFloat() / (bars.size - 1).coerceAtLeast(1)
                val barH = (totalH * bars[i]).coerceAtLeast(3.dp.toPx())
                val top = (totalH - barH) / 2f
                val played = normalized <= fraction
                val nearHead = abs(centerX - headX) < slotW * 1.4f
                val color = when {
                    nearHead && dragging -> Color.White
                    played -> playedColor
                    else -> unplayedColor
                }
                drawRoundRect(
                    color = color,
                    topLeft = Offset(centerX - barW / 2f, top),
                    size = Size(barW, barH),
                    cornerRadius = radius,
                )
            }

            // Crisp playhead needle
            val needleColor = if (dragging) Color.White else Color.White.copy(alpha = 0.92f)
            val needleW = if (dragging) 2.5.dp.toPx() else 1.8.dp.toPx()
            drawRoundRect(
                color = needleColor,
                topLeft = Offset((headX - needleW / 2f).coerceIn(0f, totalW - needleW), 0f),
                size = Size(needleW, totalH),
                cornerRadius = CornerRadius(needleW / 2f, needleW / 2f),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = formatPlaybackClock(elapsedMs),
                color = Color.White.copy(alpha = 0.68f),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
            )
            Text(
                text = if (durationMs > 0L) "-${formatPlaybackClock(remainingMs)}" else "--:--",
                color = Color.White.copy(alpha = 0.68f),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

private fun generateWaveformBars(seedKey: String, count: Int): FloatArray {
    var seed = seedKey.hashCode().toLong() * 6364136223846793005L + 1442695040888963407L
    return FloatArray(count) { i ->
        seed = seed * 6364136223846793005L + 1442695040888963407L
        val rnd = (((seed ushr 33) and 0xFFFF).toFloat() / 65535f)
        val x = i.toFloat() / (count - 1).coerceAtLeast(1)
        // Musical phrase contour: gentle intro/outro, lively chorus energy in the middle.
        val envelope = 0.30f + 0.45f * sin(x * Math.PI).toFloat() +
            0.16f * abs(sin(x * Math.PI * 3.5)).toFloat()
        (envelope * (0.45f + rnd * 0.72f)).coerceIn(0.16f, 0.96f)
    }
}

internal fun formatPlaybackClock(ms: Long): String {
    val totalSeconds = (ms.coerceAtLeast(0L) / 1000.0).roundToInt()
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "$minutes:${seconds.toString().padStart(2, '0')}"
}
