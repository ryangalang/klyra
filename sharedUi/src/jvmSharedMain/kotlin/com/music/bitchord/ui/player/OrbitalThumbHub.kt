package com.music.bitchord.ui.player

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeMute
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.bitchord.ui.haptics.Haptic
import com.music.bitchord.ui.haptics.rememberHaptics
import dev.chrisbanes.haze.HazeState
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Corner thumb-arc control cluster for Art Mode:
 * - Large glowing circular Play/Pause Liquid Glass button in the right-thumb reach zone.
 * - Circular rotary volume ring surrounding Play/Pause (drag around ring to set 0..100%).
 * - Speaker icon + live volume percentage directly beneath the ring.
 * - Previous, Next, Favorite, and Three-Dot buttons neatly arranged along a smooth
 *   outer orbital arc so they never overlap each other or the ring.
 */
@Composable
fun OrbitalThumbHub(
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
    onOpenMenu: () -> Unit,
    onVolumeDrag: (Float) -> Unit,
    onVolumeRelease: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberHaptics()
    val density = LocalDensity.current
    val hubWidth = 176.dp
    val hubHeight = 196.dp
    val ringSize = 104.dp
    val playSize = 72.dp
    val orbitBtnSize = 40.dp
    // Play hub center placed toward bottom-right of the cluster box.
    val centerX = 118.dp
    val centerY = 112.dp
    val orbitRadius = 76.dp

    val safeVolume = volumeLevel.coerceIn(0f, 1f)
    val playScale by animateFloatAsState(
        targetValue = if (isPlaying) 1.0f else 0.94f,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
        label = "orbital-play-scale",
    )

    var ringCenterPx by remember { mutableFloatStateOf(0f) }

    Column(
        modifier = modifier.width(hubWidth),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(modifier = Modifier.width(hubWidth).height(hubHeight - 24.dp)) {
            // Circular rotary volume ring surrounding Play/Pause
            Box(
                modifier = Modifier
                    .size(ringSize)
                    .offset(x = centerX - ringSize / 2, y = centerY - ringSize / 2)
                    .onSizeChanged { ringCenterPx = it.width / 2f }
                    .pointerInput(Unit) {
                        var lastStep = -1
                        detectDragGestures(
                            onDragStart = { offset ->
                                val next = angleToVolume(offset.x, offset.y, ringCenterPx, ringCenterPx)
                                lastStep = (next * 20).roundToInt()
                                onVolumeDrag(next)
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                val next = angleToVolume(change.position.x, change.position.y, ringCenterPx, ringCenterPx)
                                val step = (next * 20).roundToInt()
                                if (step != lastStep) {
                                    lastStep = step
                                    haptics.play(Haptic.Tick)
                                }
                                onVolumeDrag(next)
                            },
                            onDragEnd = onVolumeRelease,
                            onDragCancel = onVolumeRelease,
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeW = 4.5.dp.toPx()
                    val inset = strokeW / 2f + 2.dp.toPx()
                    val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                    val topLeft = Offset(inset, inset)
                    // Full 270-degree dial starting from bottom-left (135°) sweeping clockwise to bottom-right (45°).
                    drawArc(
                        color = Color.White.copy(alpha = 0.16f),
                        startAngle = 135f,
                        sweepAngle = 270f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round),
                    )
                    val activeSweep = 270f * safeVolume
                    if (activeSweep > 0.5f) {
                        drawArc(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    Color(0xFFF5D89B),
                                    Color.White,
                                    Color(0xFFF5C97B),
                                    Color.White,
                                ),
                            ),
                            startAngle = 135f,
                            sweepAngle = activeSweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round),
                        )
                        // Subtle glowing thumb knob at the end of the active arc
                        val knobAngleRad = (135f + activeSweep) * (PI / 180.0)
                        val r = arcSize.width / 2f
                        val cx = size.width / 2f + (r * cos(knobAngleRad)).toFloat()
                        val cy = size.height / 2f + (r * sin(knobAngleRad)).toFloat()
                        drawCircle(
                            color = Color(0xFFF5C97B).copy(alpha = 0.35f),
                            radius = 7.dp.toPx(),
                            center = Offset(cx, cy),
                        )
                        drawCircle(
                            color = Color.White,
                            radius = 3.5.dp.toPx(),
                            center = Offset(cx, cy),
                        )
                    }
                }

                // Glowing smoked-crystal Play/Pause center button
                Box(
                    modifier = Modifier
                        .size(playSize)
                        .scale(playScale)
                        .liquidGlassHighlight(
                            shape = CircleShape,
                            hazeState = hazeState,
                            accent = Color(0xFFE7EEFF),
                            reduceDynamicBlur = reduceDynamicBlur,
                        )
                        .clickable {
                            haptics.play(if (isPlaying) Haptic.Pause else Haptic.Resume)
                            onPlayPause()
                        }
                        .semantics {
                            contentDescription = if (isPlaying) "Pause" else "Play"
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(24.dp),
                        )
                    } else {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(34.dp),
                        )
                    }
                }
            }

            // Orbit buttons arranged cleanly along the upper-left arc (zero overlap):
            // Angles in screen coords (0° = right, -90° = top, 180° = left, 135° = bottom-left)
            val orbitSpecs = buildList {
                add(OrbitItem(angleDeg = -84.0, icon = Icons.Rounded.MoreHoriz, desc = "More options", tint = Color.White) {
                    haptics.play(Haptic.Tick); onOpenMenu()
                })
                if (!controlsLocked) {
                    add(OrbitItem(angleDeg = -132.0, icon = Icons.Rounded.SkipNext, desc = "Next track", tint = Color.White) {
                        haptics.play(Haptic.SkipNext); onNext()
                    })
                    add(OrbitItem(angleDeg = 180.0, icon = Icons.Rounded.SkipPrevious, desc = "Previous track", tint = Color.White) {
                        haptics.play(Haptic.SkipPrevious); onPrevious()
                    })
                }
                if (showLike) {
                    add(
                        OrbitItem(
                            angleDeg = 132.0,
                            icon = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            desc = if (isLiked) "Remove favorite" else "Favorite",
                            tint = if (isLiked) Color(0xFFFF5C77) else Color.White,
                        ) {
                            haptics.play(if (isLiked) Haptic.ToggleOff else Haptic.ToggleOn)
                            onToggleLike()
                        },
                    )
                }
            }

            with(density) {
                val rPx = orbitRadius.toPx()
                val cXPx = centerX.toPx()
                val cYPx = centerY.toPx()
                val btnHalfPx = (orbitBtnSize / 2).toPx()
                orbitSpecs.forEach { spec ->
                    val rad = spec.angleDeg * (PI / 180.0)
                    val x = (cXPx + rPx * cos(rad) - btnHalfPx).roundToInt()
                    val y = (cYPx + rPx * sin(rad) - btnHalfPx).roundToInt()
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(x, y) }
                            .size(orbitBtnSize)
                            .liquidGlass(
                                shape = CircleShape,
                                hazeState = hazeState,
                                blurRadius = 22.dp,
                                tintAlpha = 0.50f,
                                borderAlpha = 0.30f,
                                elevation = 8.dp,
                                reduceDynamicBlur = reduceDynamicBlur,
                            )
                            .clickable(onClick = spec.onClick)
                            .semantics { contentDescription = spec.desc },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = spec.icon,
                            contentDescription = null,
                            tint = spec.tint,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }

        // Speaker icon + live volume percentage directly below the rotary ring
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.offset(x = 28.dp),
        ) {
            Icon(
                imageVector = when {
                    safeVolume <= 0.01f -> Icons.AutoMirrored.Rounded.VolumeMute
                    safeVolume < 0.5f -> Icons.AutoMirrored.Rounded.VolumeDown
                    else -> Icons.AutoMirrored.Rounded.VolumeUp
                },
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.78f),
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = "${(safeVolume * 100).roundToInt()}%",
                color = Color.White.copy(alpha = 0.88f),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
        Spacer(Modifier.height(2.dp))
    }
}

private data class OrbitItem(
    val angleDeg: Double,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val desc: String,
    val tint: Color,
    val onClick: () -> Unit,
)

/** Maps a drag point around the rotary ring (135°→405° clockwise) into 0f..1f. */
private fun angleToVolume(x: Float, y: Float, cx: Float, cy: Float): Float {
    val deg = (atan2(y - cy, x - cx) * (180.0 / PI)).toFloat()
    val fromStart = ((deg - 135f) % 360f + 360f) % 360f
    // Clamp the dead zone at the bottom (270..360) cleanly to 0 or 1.
    return when {
        fromStart <= 270f -> (fromStart / 270f).coerceIn(0f, 1f)
        fromStart < 315f -> 1f
        else -> 0f
    }
}
