package com.music.bitchord.ui.player

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.music.bitchord.ui.icons.BitChordIcons
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Realistic, hardware-inspired Vinyl Turntable artwork presentation.
 *
 * - Spins at a relaxed 33⅓ RPM visual rate scaled by [animationIntensity] ONLY while
 *   [isPlaying] is true, [reducedMotion] is false, and the app is foregrounded.
 * - Retains exact platter rotation angle on pause/resume so motion never snaps back.
 * - Articulated tonearm smoothly lifts onto the vinyl when playing and slowly tracks
 *   inward across the grooves proportionally to playback [progress] (0f..1f).
 */
@Composable
fun VinylTurntableArtwork(
    trackKey: String,
    artworkModel: Any?,
    isPlaying: Boolean,
    progress: Float,
    darkTheme: Boolean,
    reducedMotion: Boolean,
    isForeground: Boolean = true,
    animationIntensity: Float = 1f,
    modifier: Modifier = Modifier,
) {
    val clampedProgress = progress.coerceIn(0f, 1f)
    val shouldAnimate = isPlaying && !reducedMotion && isForeground
    var angleDeg by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(shouldAnimate, animationIntensity) {
        if (!shouldAnimate) return@LaunchedEffect
        var lastNanos = 0L
        // Visual RPM slightly gentler than literal 33⅓ RPM so artwork stays legible on phones.
        val degPerSecond = (54f * animationIntensity.coerceIn(0.25f, 1.4f))
        while (true) {
            withFrameNanos { now ->
                if (lastNanos != 0L) {
                    val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.064f)
                    angleDeg = (angleDeg + degPerSecond * dt) % 360f
                }
                lastNanos = now
            }
        }
    }

    // Tonearm pivots from parked rest (-28°) onto outer groove (19°) and tracks to inner groove (39°).
    val targetArmAngle = if (isPlaying) 19f + (clampedProgress * 20f) else -28f
    val armAngle by animateFloatAsState(
        targetValue = targetArmAngle,
        animationSpec = if (reducedMotion) tween(0) else spring(dampingRatio = 0.78f, stiffness = 95f),
        label = "vinyl-tonearm-angle",
    )

    val plinthBase = if (darkTheme) Color(0xFF191B20) else Color(0xFFE7E8ED)
    val plinthHighlight = if (darkTheme) Color(0xFF2B2E36) else Color(0xFFFFFFFF)
    val plinthRim = if (darkTheme) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.10f)
    val metalTone = if (darkTheme) Color(0xFFBFC4CF) else Color(0xFF565B66)

    BoxWithConstraints(
        modifier = modifier.aspectRatio(1.06f),
        contentAlignment = Alignment.Center,
    ) {
        val w = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val h = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val discSizeDp = minOf(maxWidth, maxHeight) * 0.76f
        val sleeveSizeDp = discSizeDp * 0.90f
        val labelSizeDp = discSizeDp * 0.36f

        // Brushed glass-metal turntable plinth base
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(plinthHighlight.copy(alpha = 0.42f), plinthBase.copy(alpha = 0.88f)),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height),
                ),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.minDimension * 0.08f),
            )
            drawRoundRect(
                color = plinthRim,
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.minDimension * 0.08f),
                style = Stroke(width = 1.5.dp.toPx()),
            )
            // Subtle power/speed strobe LED indicator at bottom-left
            val ledCenter = Offset(size.width * 0.09f, size.height * 0.91f)
            drawCircle(
                color = if (isPlaying) Color(0xFF4ADE80).copy(alpha = 0.28f) else Color.Transparent,
                radius = size.minDimension * 0.028f,
                center = ledCenter,
            )
            drawCircle(
                color = if (isPlaying) Color(0xFF4ADE80) else Color.Gray.copy(alpha = 0.45f),
                radius = size.minDimension * 0.011f,
                center = ledCenter,
            )
        }

        // Tucked album sleeve behind the vinyl record (left side)
        Box(
            modifier = Modifier
                .size(sleeveSizeDp)
                .offset { IntOffset((-w * 0.14f).roundToInt(), (h * 0.01f).roundToInt()) }
                .graphicsLayer {
                    rotationZ = -4.5f
                    shadowElevation = 18f
                    shape = RoundedCornerShape(10.dp)
                    clip = true
                }
                .background(if (darkTheme) Color(0xFF23252B) else Color(0xFFDCDFE6)),
        ) {
            Crossfade(targetState = trackKey to artworkModel, animationSpec = tween(380), label = "vinyl-sleeve") { (_, model) ->
                if (model != null) {
                    AsyncImage(
                        model = model,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = BitChordIcons.MusicNote,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.3f),
                            modifier = Modifier.size(36.dp),
                        )
                    }
                }
            }
            // Subtle vinyl sleeve spine crease & matte lighting
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color.Black.copy(alpha = 0.25f), Color.Transparent, Color.White.copy(alpha = 0.10f)),
                    ),
                )
            }
        }

        // Vinyl platter + spinning record + center album label
        Box(
            modifier = Modifier
                .size(discSizeDp)
                .offset { IntOffset((w * 0.085f).roundToInt(), (h * 0.01f).roundToInt()) },
            contentAlignment = Alignment.Center,
        ) {
            // Static brushed platter rim underneath the spinning record
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = size.minDimension / 2f
                drawCircle(
                    color = Color.Black.copy(alpha = if (darkTheme) 0.55f else 0.26f),
                    radius = r * 1.03f,
                    center = Offset(center.x + r * 0.03f, center.y + r * 0.05f),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF0E0F12), Color(0xFF191B20), Color(0xFF0A0B0D)),
                        radius = r,
                    ),
                    radius = r,
                )
                // Grooves (dense subtle concentric rings)
                val grooveStart = r * 0.42f
                val grooveEnd = r * 0.96f
                val rings = 28
                for (i in 0 until rings) {
                    val frac = i / rings.toFloat()
                    val gr = grooveStart + (grooveEnd - grooveStart) * frac
                    val alpha = if (i % 4 == 0) 0.13f else 0.055f
                    drawCircle(
                        color = Color.White.copy(alpha = alpha),
                        radius = gr,
                        style = Stroke(width = if (i % 4 == 0) 1.1f else 0.7f),
                    )
                }
                // Stationary angled studio light reflection across vinyl surface
                drawArc(
                    brush = Brush.sweepGradient(
                        0f to Color.Transparent,
                        0.08f to Color.White.copy(alpha = 0.16f),
                        0.18f to Color.Transparent,
                        0.50f to Color.Transparent,
                        0.58f to Color.White.copy(alpha = 0.13f),
                        0.68f to Color.Transparent,
                        1f to Color.Transparent,
                    ),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = true,
                    alpha = 0.85f,
                )
                // Subtle outer edge sheen
                drawCircle(
                    color = Color.White.copy(alpha = 0.16f),
                    radius = r * 0.985f,
                    style = Stroke(width = 1.2.dp.toPx()),
                )
            }

            // Rotating layer (label + subtle angular shine mark so rotation is clearly legible)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { rotationZ = angleDeg },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val r = size.minDimension / 2f
                    // Delicate run-out glint lines rotating with the record
                    for (angle in listOf(22f, 202f)) {
                        val rad = Math.toRadians(angle.toDouble())
                        val startR = r * 0.44f
                        val endR = r * 0.93f
                        drawLine(
                            color = Color.White.copy(alpha = 0.09f),
                            start = Offset(center.x + (cos(rad) * startR).toFloat(), center.y + (sin(rad) * startR).toFloat()),
                            end = Offset(center.x + (cos(rad) * endR).toFloat(), center.y + (sin(rad) * endR).toFloat()),
                            strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    }
                }

                // Center album artwork label
                Box(
                    modifier = Modifier
                        .size(labelSizeDp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center,
                ) {
                    Crossfade(targetState = trackKey to artworkModel, animationSpec = tween(320), label = "vinyl-label") { (_, model) ->
                        if (model != null) {
                            AsyncImage(
                                model = model,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.radialGradient(
                                            listOf(Color(0xFF4A4E5A), Color(0xFF1E2027)),
                                        ),
                                    ),
                            )
                        }
                    }
                    // Inner label ring & metallic spindle hole
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            color = Color.Black.copy(alpha = 0.25f),
                            radius = size.minDimension * 0.49f,
                            style = Stroke(width = 1.5.dp.toPx()),
                        )
                        drawCircle(
                            color = if (darkTheme) Color(0xFF0A0B0D) else Color(0xFFDDE0E7),
                            radius = size.minDimension * 0.085f,
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.55f),
                            radius = size.minDimension * 0.06f,
                            style = Stroke(width = 1.dp.toPx()),
                        )
                    }
                }
            }
        }

        // Articulated tonearm anchored at top-right of plinth
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawTonearm(
                pivot = Offset(size.width * 0.875f, size.height * 0.165f),
                armLength = size.minDimension * 0.57f,
                angleDeg = armAngle,
                metalTone = metalTone,
                darkTheme = darkTheme,
            )
        }
    }
}

private fun DrawScope.drawTonearm(
    pivot: Offset,
    armLength: Float,
    angleDeg: Float,
    metalTone: Color,
    darkTheme: Boolean,
) {
    // Gimbal housing base
    drawCircle(
        color = Color.Black.copy(alpha = if (darkTheme) 0.55f else 0.22f),
        radius = armLength * 0.145f,
        center = Offset(pivot.x + 3f, pivot.y + 5f),
    )
    drawCircle(
        brush = Brush.radialGradient(
            listOf(metalTone.copy(alpha = 0.9f), Color(0xFF2B2E35)),
            center = Offset(pivot.x - 4f, pivot.y - 4f),
            radius = armLength * 0.16f,
        ),
        radius = armLength * 0.13f,
        center = pivot,
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.25f),
        radius = armLength * 0.13f,
        center = pivot,
        style = Stroke(width = 1.2.dp.toPx()),
    )

    rotate(degrees = angleDeg, pivot = pivot) {
        // Counterweight behind pivot
        val weightTop = Offset(pivot.x, pivot.y - armLength * 0.18f)
        drawLine(
            color = Color(0xFF3E424C),
            start = pivot,
            end = weightTop,
            strokeWidth = armLength * 0.085f,
            cap = StrokeCap.Round,
        )

        // Subtle arm shadow
        val armPath = Path().apply {
            moveTo(pivot.x, pivot.y)
            lineTo(pivot.x, pivot.y + armLength * 0.62f)
            quadraticTo(
                pivot.x - armLength * 0.01f,
                pivot.y + armLength * 0.78f,
                pivot.x - armLength * 0.08f,
                pivot.y + armLength * 0.90f,
            )
        }
        drawPath(
            path = armPath,
            color = Color.Black.copy(alpha = 0.30f),
            style = Stroke(width = armLength * 0.042f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        drawPath(
            path = armPath,
            brush = Brush.linearGradient(listOf(metalTone, Color.White.copy(alpha = 0.85f), metalTone)),
            style = Stroke(width = armLength * 0.028f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )

        // Headshell & cartridge at end of arm
        val tip = Offset(pivot.x - armLength * 0.095f, pivot.y + armLength * 0.93f)
        rotate(degrees = 20f, pivot = tip) {
            drawRoundRect(
                color = if (darkTheme) Color(0xFF23252C) else Color(0xFF2D3038),
                topLeft = Offset(tip.x - armLength * 0.045f, tip.y - armLength * 0.055f),
                size = Size(armLength * 0.09f, armLength * 0.16f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f),
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.85f),
                radius = armLength * 0.016f,
                center = Offset(tip.x, tip.y + armLength * 0.09f),
            )
        }
    }

    // Center pivot cap
    drawCircle(
        color = Color(0xFF1E2025),
        radius = armLength * 0.055f,
        center = pivot,
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.45f),
        radius = armLength * 0.025f,
        center = pivot,
    )
}
