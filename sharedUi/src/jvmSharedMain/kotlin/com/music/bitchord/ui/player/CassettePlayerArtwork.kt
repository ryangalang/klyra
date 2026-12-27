package com.music.bitchord.ui.player

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.music.bitchord.ui.icons.BitChordIcons
import kotlin.math.cos
import kotlin.math.sin

/**
 * Tactile, modern Cassette Player artwork presentation.
 *
 * - Both toothed tape reels rotate smoothly ONLY while [isPlaying] is true,
 *   [reducedMotion] is false, and the app is foregrounded.
 * - Left magnetic tape pack shrinks and right pack grows proportionally to [progress] (0f..1f).
 * - Authentic printed cassette label displays the real album artwork, title, artist, and SIDE A.
 */
@Composable
fun CassettePlayerArtwork(
    trackKey: String,
    title: String,
    artist: String,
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
    var reelAngle by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(shouldAnimate, animationIntensity) {
        if (!shouldAnimate) return@LaunchedEffect
        var lastNanos = 0L
        val degPerSecond = 88f * animationIntensity.coerceIn(0.25f, 1.4f)
        while (true) {
            withFrameNanos { now ->
                if (lastNanos != 0L) {
                    val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.064f)
                    reelAngle = (reelAngle + degPerSecond * dt) % 360f
                }
                lastNanos = now
            }
        }
    }

    val shellTop = if (darkTheme) Color(0xFF282B33) else Color(0xFFECEEF3)
    val shellBottom = if (darkTheme) Color(0xFF14161B) else Color(0xFFCFD3DC)
    val shellBorder = if (darkTheme) Color.White.copy(alpha = 0.20f) else Color.Black.copy(alpha = 0.16f)
    val labelSurface = if (darkTheme) Color(0xFFF3EFE6) else Color(0xFFFFFCF5)
    val labelInk = Color(0xFF1B1B1F)
    val accentBar = if (darkTheme) Color(0xFFDC6B42) else Color(0xFFC9552E)

    BoxWithConstraints(
        modifier = modifier.aspectRatio(1.52f),
        contentAlignment = Alignment.Center,
    ) {
        val cornerRadius = (minOf(maxWidth, maxHeight) * 0.07f).coerceAtLeast(10.dp)
        val cassetteHeight = maxHeight

        // Outer translucent cassette shell + screws + bottom head bridge
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cr = CornerRadius(cornerRadius.toPx())
            drawRoundRect(
                color = Color.Black.copy(alpha = if (darkTheme) 0.52f else 0.20f),
                topLeft = Offset(0f, size.height * 0.04f),
                size = size,
                cornerRadius = cr,
            )
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(shellTop, shellBottom)),
                cornerRadius = cr,
            )
            drawRoundRect(
                color = shellBorder,
                cornerRadius = cr,
                style = Stroke(width = 1.6.dp.toPx()),
            )
            // Subtle molded grip ribs along left & right edges
            val ribCount = 5
            for (i in 0 until ribCount) {
                val y = size.height * (0.28f + i * 0.08f)
                drawLine(
                    color = shellBorder.copy(alpha = 0.55f),
                    start = Offset(size.width * 0.025f, y),
                    end = Offset(size.width * 0.045f, y),
                    strokeWidth = 1.3.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = shellBorder.copy(alpha = 0.55f),
                    start = Offset(size.width * 0.955f, y),
                    end = Offset(size.width * 0.975f, y),
                    strokeWidth = 1.3.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
            // Corner Phillips screws
            val sx = size.width * 0.055f
            val sy = size.height * 0.095f
            listOf(
                Offset(sx, sy),
                Offset(size.width - sx, sy),
                Offset(sx, size.height - sy),
                Offset(size.width - sx, size.height - sy),
            ).forEach { pos ->
                drawScrew(pos, size.minDimension * 0.026f, darkTheme)
            }
        }

        // Authentic printed label panel
        Column(
            modifier = Modifier
                .fillMaxWidth(0.84f)
                .fillMaxHeight(0.62f)
                .align(Alignment.TopCenter)
                .padding(top = maxHeight * 0.11f)
                .clip(RoundedCornerShape(8.dp))
                .background(labelSurface),
        ) {
            // Top accent header strip with metadata and album artwork thumbnail
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(cassetteHeight * 0.25f)
                    .background(labelSurface)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(cassetteHeight * 0.19f)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFF23252C)),
                    contentAlignment = Alignment.Center,
                ) {
                    Crossfade(targetState = trackKey to artworkModel, animationSpec = tween(320), label = "cassette-art") { (_, model) ->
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
                                tint = Color.White.copy(alpha = 0.45f),
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title.ifBlank { "Untitled Track" },
                        color = labelInk,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = artist.ifBlank { "Unknown Artist" },
                        color = labelInk.copy(alpha = 0.68f),
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "SIDE A",
                        color = accentBar,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp,
                    )
                    Text(
                        text = "KLYRA C-90",
                        color = labelInk.copy(alpha = 0.48f),
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }

            // Thin orange/terracotta stripe typical of studio cassettes
            Box(Modifier.fillMaxWidth().height(3.dp).background(accentBar))

            // Transparent center window housing the magnetic tape packs & dual spinning reels
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF121318)),
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val leftCenter = Offset(size.width * 0.25f, size.height * 0.5f)
                    val rightCenter = Offset(size.width * 0.75f, size.height * 0.5f)
                    val hubRadius = size.minDimension * 0.28f
                    val maxPackRadius = size.minDimension * 0.47f
                    val minPackRadius = hubRadius * 1.12f

                    // Supply reel shrinks as track plays; take-up reel grows
                    val leftPack = maxPackRadius - (maxPackRadius - minPackRadius) * clampedProgress
                    val rightPack = minPackRadius + (maxPackRadius - minPackRadius) * clampedProgress

                    // Tape pack ribbon layers
                    drawCircle(color = Color(0xFF3A2419), radius = leftPack, center = leftCenter)
                    drawCircle(color = Color(0xFF281810), radius = leftPack * 0.88f, center = leftCenter, style = Stroke(width = 1.4f))
                    drawCircle(color = Color(0xFF3A2419), radius = rightPack, center = rightCenter)
                    drawCircle(color = Color(0xFF281810), radius = rightPack * 0.88f, center = rightCenter, style = Stroke(width = 1.4f))

                    // Connecting magnetic tape strand across the window
                    drawLine(
                        color = Color(0xFF4B2F21).copy(alpha = 0.75f),
                        start = Offset(leftCenter.x, leftCenter.y + leftPack * 0.92f),
                        end = Offset(rightCenter.x, rightCenter.y + rightPack * 0.92f),
                        strokeWidth = 2.dp.toPx(),
                    )

                    // Spinning toothed hub reels
                    drawReel(leftCenter, hubRadius, reelAngle)
                    drawReel(rightCenter, hubRadius, reelAngle)

                    // Diagonal frosted glass reflection over window
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(Color.White.copy(alpha = 0.14f), Color.Transparent, Color.White.copy(alpha = 0.06f)),
                            start = Offset.Zero,
                            end = Offset(size.width, size.height),
                        ),
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
        }

        // Trapezoidal bottom magnetic head housing with guide holes
        Canvas(
            modifier = Modifier
                .fillMaxWidth(0.68f)
                .fillMaxHeight(0.22f)
                .align(Alignment.BottomCenter),
        ) {
            val trap = Path().apply {
                moveTo(size.width * 0.07f, 0f)
                lineTo(size.width * 0.93f, 0f)
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            }
            drawPath(
                path = trap,
                color = if (darkTheme) Color(0xFF0E1014).copy(alpha = 0.82f) else Color(0xFFBEC3CE).copy(alpha = 0.90f),
            )
            drawPath(
                path = trap,
                color = shellBorder,
                style = Stroke(width = 1.2.dp.toPx()),
            )
            // Guide holes (left capstan, center pin, right capstan)
            val holeColor = if (darkTheme) Color(0xFF050608) else Color(0xFF3E424D)
            val hy = size.height * 0.54f
            listOf(0.22f, 0.50f, 0.78f).forEachIndexed { idx, xFrac ->
                drawCircle(
                    color = holeColor,
                    radius = size.minDimension * (if (idx == 1) 0.15f else 0.18f),
                    center = Offset(size.width * xFrac, hy),
                )
            }
            // Playing tape indicator LED bar
            drawLine(
                color = if (isPlaying) accentBar else Color.Gray.copy(alpha = 0.35f),
                start = Offset(size.width * 0.34f, size.height * 0.16f),
                end = Offset(size.width * 0.66f, size.height * 0.16f),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }
    }
}

private fun DrawScope.drawScrew(center: Offset, radius: Float, darkTheme: Boolean) {
    drawCircle(
        color = if (darkTheme) Color(0xFF454A56) else Color(0xFF9EA4B0),
        radius = radius,
        center = center,
    )
    drawLine(
        color = Color.Black.copy(alpha = 0.45f),
        start = Offset(center.x - radius * 0.55f, center.y),
        end = Offset(center.x + radius * 0.55f, center.y),
        strokeWidth = 1.2f,
    )
    drawLine(
        color = Color.Black.copy(alpha = 0.45f),
        start = Offset(center.x, center.y - radius * 0.55f),
        end = Offset(center.x, center.y + radius * 0.55f),
        strokeWidth = 1.2f,
    )
}

private fun DrawScope.drawReel(center: Offset, radius: Float, angleDeg: Float) {
    drawCircle(color = Color(0xFFECEFF4), radius = radius, center = center)
    drawCircle(color = Color(0xFF14151A), radius = radius * 0.68f, center = center)
    rotate(degrees = angleDeg, pivot = center) {
        val teeth = 6
        for (i in 0 until teeth) {
            val rad = Math.toRadians((i * 360.0 / teeth))
            val inner = Offset(center.x + (cos(rad) * radius * 0.32f).toFloat(), center.y + (sin(rad) * radius * 0.32f).toFloat())
            val outer = Offset(center.x + (cos(rad) * radius * 0.78f).toFloat(), center.y + (sin(rad) * radius * 0.78f).toFloat())
            drawLine(
                color = Color(0xFFECEFF4),
                start = inner,
                end = outer,
                strokeWidth = radius * 0.24f,
                cap = StrokeCap.Butt,
            )
        }
    }
    drawCircle(color = Color(0xFFECEFF4), radius = radius * 0.26f, center = center, style = Stroke(width = 1.2f))
}
