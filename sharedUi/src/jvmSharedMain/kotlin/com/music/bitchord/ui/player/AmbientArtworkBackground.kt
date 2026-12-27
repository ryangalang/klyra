package com.music.bitchord.ui.player

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.lerp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Palette-backed animated ambient radial gradient backdrop used by Art Mode
 * and Giant Moon Vinyl Mode.
 *
 * Uses [rememberArtworkColors] (which runs AndroidX Palette on Android and a
 * matching swatch extractor on Desktop) and reads animated color/phase values
 * strictly inside the draw phase so track transitions and drift never trigger
 * full-screen recompositions.
 */
@Composable
fun AmbientArtworkBackground(
    imageUrl: String?,
    isPlaying: Boolean,
    isForeground: Boolean,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
    darkness: Float = 0.42f,
    animationIntensity: Float = 1f,
) {
    val palette = rememberArtworkColors(imageUrl = imageUrl)
    val c0Target = remember(palette.colors) { palette.colors.getOrElse(0) { Color(0xFF2E3250) } }
    val c1Target = remember(palette.colors) { palette.colors.getOrElse(1) { Color(0xFF4A314D) } }
    val c2Target = remember(palette.colors) { palette.colors.getOrElse(2) { Color(0xFF1D3548) } }
    val c3Target = remember(palette.colors) { palette.colors.getOrElse(3) { Color(0xFF161922) } }

    val colorSpec = if (reducedMotion) {
        snap<Color>()
    } else {
        spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessVeryLow)
    }

    val c0 = animateColorAsState(lerp(c0Target, Color(0xFF0A0B0F), darkness), colorSpec, label = "amb0")
    val c1 = animateColorAsState(lerp(c1Target, Color(0xFF090A0E), darkness + 0.08f), colorSpec, label = "amb1")
    val c2 = animateColorAsState(lerp(c2Target, Color(0xFF08090C), darkness + 0.14f), colorSpec, label = "amb2")
    val c3 = animateColorAsState(lerp(c3Target, Color(0xFF06070A), 0.78f), colorSpec, label = "amb3")

    val shouldDrift = isPlaying && isForeground && !reducedMotion && animationIntensity > 0f
    val phaseState = if (shouldDrift) {
        val transition = rememberInfiniteTransition(label = "ambient-drift")
        val durationMs = (24_000f / animationIntensity.coerceIn(0.25f, 1.4f)).toInt().coerceAtLeast(10_000)
        transition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = durationMs, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "ambient-phase",
        )
    } else {
        null
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val angle = phaseState?.value ?: 0.35f

        // Deep obsidian base
        drawRect(color = c3.value)

        // Upper-right radiant glow (illuminates the tonearm / upper horizon)
        val p0 = Offset(
            x = w * (0.76f + 0.09f * cos(angle)),
            y = h * (0.20f + 0.06f * sin(angle * 0.9f)),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(c0.value.copy(alpha = 0.72f), Color.Transparent),
                center = p0,
                radius = maxOf(w, h) * 0.78f,
            ),
            radius = maxOf(w, h) * 0.78f,
            center = p0,
        )

        // Mid-left color aura (sits softly behind the artwork / vinyl rim)
        val p1 = Offset(
            x = w * (0.20f + 0.08f * sin(angle + 1.2f)),
            y = h * (0.42f + 0.07f * cos(angle * 0.8f)),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(c1.value.copy(alpha = 0.62f), Color.Transparent),
                center = p1,
                radius = maxOf(w, h) * 0.72f,
            ),
            radius = maxOf(w, h) * 0.72f,
            center = p1,
        )

        // Lower ambient floor wash
        val p2 = Offset(
            x = w * (0.62f + 0.08f * cos(angle + 2.6f)),
            y = h * (0.82f + 0.05f * sin(angle)),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(c2.value.copy(alpha = 0.50f), Color.Transparent),
                center = p2,
                radius = maxOf(w, h) * 0.68f,
            ),
            radius = maxOf(w, h) * 0.68f,
            center = p2,
        )

        // Subtle legibility vignette so white/gold typography always pops cleanly
        drawRect(brush = AmbientLegibilityScrim)
    }
}

private val AmbientLegibilityScrim = Brush.verticalGradient(
    0.0f to Color.Black.copy(alpha = 0.24f),
    0.35f to Color.Black.copy(alpha = 0.10f),
    0.72f to Color.Black.copy(alpha = 0.36f),
    1.0f to Color.Black.copy(alpha = 0.62f),
)
