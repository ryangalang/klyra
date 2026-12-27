package com.music.bitchord.ui.player

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.music.bitchord.ui.icons.BitChordIcons
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.isActive
import kotlin.math.min

/**
 * Giant Moon-scale glossy black vinyl record anchored and extending past the
 * left edge of the screen, with:
 * - Concentric realistic grooves and anisotropic specular reflections
 * - Active album artwork displayed inside the center label + spindle hole
 * - Smooth continuous 33⅓ RPM rotation when playing (holds position on pause)
 * - Animated brushed-silver S-shaped tonearm & stylus that tracks playback
 * - Compact "33⅓ RPM" Liquid Glass pill
 * - No rectangular container or grey background box around the record
 */
@Composable
fun VinylRecordComponent(
    trackKey: String,
    artworkModel: Any?,
    isPlaying: Boolean,
    progress: Float,
    isForeground: Boolean,
    reducedMotion: Boolean,
    animationIntensity: Float,
    hazeState: HazeState?,
    reduceDynamicBlur: Boolean,
    modifier: Modifier = Modifier,
) {
    val shouldSpin = isPlaying && isForeground && !reducedMotion && animationIntensity > 0f
    var rotationDeg by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(shouldSpin, animationIntensity) {
        if (!shouldSpin) return@LaunchedEffect
        var lastNanos = withFrameNanos { it }
        // Real 33⅓ RPM = 200°/sec; scaled nicely for visual elegance and battery life.
        val degPerSec = 52f * animationIntensity.coerceIn(0.25f, 1.4f)
        while (isActive) {
            val now = withFrameNanos { it }
            val dtSec = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.08f)
            lastNanos = now
            rotationDeg = (rotationDeg + degPerSec * dtSec) % 360f
        }
    }

    // Tonearm rests off the vinyl edge when paused, tracks gently inward as song plays.
    val armTargetDeg = if (isPlaying) {
        26f + progress.coerceIn(0f, 1f) * 16f
    } else {
        6f
    }
    val armAngle by animateFloatAsState(
        targetValue = armTargetDeg,
        animationSpec = if (reducedMotion) spring(stiffness = Spring.StiffnessHigh) else spring(
            dampingRatio = 0.82f,
            stiffness = Spring.StiffnessLow,
        ),
        label = "moon-tonearm-angle",
    )

    BoxWithConstraints(modifier = modifier) {
        val w = maxWidth
        val h = maxHeight
        val discSize = min(h.value, w.value * 0.96f).dp
        // Anchor oversized disc so its center sits just inside the left edge,
        // letting the vinyl curve past the left screen border like a giant moon.
        val discOffsetX = -(discSize * 0.34f)
        val discOffsetY = (h - discSize) / 2

        // Spinning Vinyl Disc + Center Artwork Label
        Box(
            modifier = Modifier
                .size(discSize)
                .offset(x = discOffsetX, y = discOffsetY)
                .graphicsLayer { rotationZ = rotationDeg },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = size.minDimension / 2f
                val c = center

                // Soft celestial rim shadow
                drawCircle(
                    brush = Brush.radialGradient(
                        0.82f to Color.Black.copy(alpha = 0.65f),
                        1.0f to Color.Transparent,
                        center = c,
                        radius = r * 1.02f,
                    ),
                    radius = r * 1.02f,
                    center = c,
                )

                // Deep obsidian vinyl body
                drawCircle(
                    brush = Brush.radialGradient(
                        0.0f to Color(0xFF0A0A0C),
                        0.36f to Color(0xFF0E0E11),
                        0.92f to Color(0xFF15161B),
                        0.985f to Color(0xFF282A32),
                        1.0f to Color(0xFF08080A),
                        center = c,
                        radius = r,
                    ),
                    radius = r,
                    center = c,
                )

                // Subtle anisotropic specular sheen across the grooves
                drawCircle(
                    brush = Brush.sweepGradient(
                        0.00f to Color.Transparent,
                        0.12f to Color.White.copy(alpha = 0.14f),
                        0.22f to Color.Transparent,
                        0.50f to Color.Transparent,
                        0.62f to Color.White.copy(alpha = 0.16f),
                        0.72f to Color.Transparent,
                        1.00f to Color.Transparent,
                        center = c,
                    ),
                    radius = r * 0.96f,
                    center = c,
                )

                // Realistic concentric vinyl micro-grooves
                val grooveStart = r * 0.44f
                val grooveEnd = r * 0.955f
                val grooveStep = 4.2.dp.toPx()
                var gr = grooveStart
                var idx = 0
                while (gr < grooveEnd) {
                    val alpha = if (idx % 5 == 0) 0.14f else 0.055f
                    drawCircle(
                        color = Color.White.copy(alpha = alpha),
                        radius = gr,
                        center = c,
                        style = Stroke(width = if (idx % 5 == 0) 1.dp.toPx() else 0.6.dp.toPx()),
                    )
                    gr += grooveStep
                    idx++
                }

                // Glossy outer bevel highlight
                drawCircle(
                    color = Color.White.copy(alpha = 0.20f),
                    radius = r * 0.99f,
                    center = c,
                    style = Stroke(width = 1.2.dp.toPx()),
                )

                // Lead-in / run-out ring border around artwork center label
                drawCircle(
                    color = Color.White.copy(alpha = 0.18f),
                    radius = r * 0.43f,
                    center = c,
                    style = Stroke(width = 1.dp.toPx()),
                )
            }

            // Active album artwork as crisp circular center label
            Box(
                modifier = Modifier
                    .fillMaxSize(0.415f)
                    .aspectRatio(1f)
                    .clip(CircleShape)
                    .background(Color(0xFF1D2028))
                    .border(1.5.dp, Color.White.copy(alpha = 0.22f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Crossfade(
                    targetState = trackKey to artworkModel,
                    animationSpec = tween(320),
                    label = "moon-vinyl-label",
                ) { (_, model) ->
                    if (model != null) {
                        AsyncImage(
                            model = model,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Icon(
                            imageVector = BitChordIcons.MusicNote,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.65f),
                            modifier = Modifier.size(36.dp),
                        )
                    }
                }
                // Center metallic spindle ring & hole
                Canvas(modifier = Modifier.size(22.dp)) {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.55f),
                        radius = size.minDimension / 2f,
                        style = Stroke(width = 1.8.dp.toPx()),
                    )
                    drawCircle(
                        color = Color(0xFF0A0B0E),
                        radius = size.minDimension * 0.30f,
                    )
                }
            }
        }

        // Brushed-silver S-shaped Tonearm & Stylus pivoted at upper-right
        Canvas(modifier = Modifier.fillMaxSize()) {
            val pivot = Offset(x = size.width * 0.80f, y = size.height * 0.16f)
            val armLen = size.height * 0.54f

            // Gimbal mount shadow & metallic rings
            drawCircle(
                color = Color.Black.copy(alpha = 0.55f),
                radius = 28.dp.toPx(),
                center = pivot + Offset(2.dp.toPx(), 4.dp.toPx()),
            )
            drawCircle(
                brush = Brush.linearGradient(
                    listOf(Color(0xFFE7EAF0), Color(0xFF6B707B), Color(0xFFC8CDD8)),
                    start = pivot - Offset(24.dp.toPx(), 24.dp.toPx()),
                    end = pivot + Offset(24.dp.toPx(), 24.dp.toPx()),
                ),
                radius = 24.dp.toPx(),
                center = pivot,
            )
            drawCircle(
                color = Color(0xFF20232B),
                radius = 16.dp.toPx(),
                center = pivot,
            )
            drawCircle(
                brush = Brush.linearGradient(
                    listOf(Color(0xFFF3F5F8), Color(0xFF8C929F)),
                ),
                radius = 10.dp.toPx(),
                center = pivot,
            )

            rotate(degrees = armAngle, pivot = pivot) {
                // Counterweight behind pivot
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        listOf(Color(0xFF6A6F7A), Color(0xFFE2E6EE), Color(0xFF5D626D)),
                    ),
                    topLeft = Offset(pivot.x - 10.dp.toPx(), pivot.y - 36.dp.toPx()),
                    size = Size(20.dp.toPx(), 20.dp.toPx()),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                )

                // Graceful S-shaped brushed-silver arm path
                val armPath = Path().apply {
                    moveTo(pivot.x, pivot.y)
                    cubicTo(
                        pivot.x + armLen * 0.08f, pivot.y + armLen * 0.30f,
                        pivot.x - armLen * 0.14f, pivot.y + armLen * 0.56f,
                        pivot.x - armLen * 0.05f, pivot.y + armLen * 0.90f,
                    )
                }
                // Soft arm shadow
                drawPath(
                    path = armPath,
                    color = Color.Black.copy(alpha = 0.40f),
                    style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round),
                )
                // Main brushed-silver tube
                drawPath(
                    path = armPath,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0xFFF2F4F8),
                            Color(0xFF8C929F),
                            Color(0xFFE1E5EC),
                            Color(0xFF7B818E),
                        ),
                        start = pivot,
                        end = Offset(pivot.x, pivot.y + armLen),
                    ),
                    style = Stroke(width = 6.5.dp.toPx(), cap = StrokeCap.Round),
                )

                // Headshell + Stylus cartridge angled cleanly onto the grooves
                val tip = Offset(pivot.x - armLen * 0.05f, pivot.y + armLen * 0.90f)
                rotate(degrees = 18f, pivot = tip) {
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            listOf(Color(0xFFECEFF5), Color(0xFF7E8491)),
                        ),
                        topLeft = Offset(tip.x - 10.dp.toPx(), tip.y - 4.dp.toPx()),
                        size = Size(20.dp.toPx(), 34.dp.toPx()),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                    )
                    // Stylus needle glow dot
                    drawCircle(
                        color = Color(0xFFF5C97B).copy(alpha = if (isPlaying) 0.9f else 0.3f),
                        radius = 2.6.dp.toPx(),
                        center = Offset(tip.x, tip.y + 26.dp.toPx()),
                    )
                }
            }
        }

        // Compact "33⅓ RPM" Liquid Glass pill near lower edge of the vinyl
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 18.dp, bottom = 14.dp)
                .liquidGlass(
                    shape = RoundedCornerShape(50),
                    hazeState = hazeState,
                    blurRadius = 20.dp,
                    tintAlpha = 0.50f,
                    borderAlpha = 0.30f,
                    elevation = 6.dp,
                    reduceDynamicBlur = reduceDynamicBlur,
                )
                .padding(horizontal = 12.dp, vertical = 5.dp),
        ) {
            Text(
                text = "33⅓ RPM",
                color = Color.White.copy(alpha = 0.90f),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.4.sp,
            )
        }
    }
}
