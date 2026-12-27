package com.music.bitchord.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.Stable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.music.bitchord.ui.components.optimizedHazeEffect
import dev.chrisbanes.haze.ExperimentalHazeApi
import dev.chrisbanes.haze.HazeInputScale
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint

/**
 * Reusable iOS 26 Liquid Glass material compatible with Chris Banes' Haze library.
 *
 * Uses a ~26.dp backdrop blur when supported and dynamic blur is enabled,
 * falling back cleanly to a smoked-crystal translucent fill with a crisp
 * diagonal specular hairline border and soft ambient shadow.
 */
@OptIn(ExperimentalHazeApi::class)
@Stable
fun Modifier.liquidGlass(
    shape: Shape,
    hazeState: HazeState? = null,
    blurRadius: Dp = 26.dp,
    tintColor: Color = Color(0xFF141720),
    tintAlpha: Float = 0.44f,
    borderAlpha: Float = 0.28f,
    borderWidth: Dp = 1.dp,
    elevation: Dp = 10.dp,
    reduceDynamicBlur: Boolean = false,
): Modifier {
    val useBackdropBlur = hazeState != null && !reduceDynamicBlur && renderEffectBlurSupported
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = borderAlpha),
            Color.White.copy(alpha = borderAlpha * 0.28f),
            Color.White.copy(alpha = borderAlpha * 0.08f),
            Color.White.copy(alpha = borderAlpha * 0.42f),
        ),
    )
    return this
        .then(
            if (elevation > 0.dp) {
                Modifier.shadow(
                    elevation = elevation,
                    shape = shape,
                    ambientColor = Color.Black.copy(alpha = 0.45f),
                    spotColor = Color.Black.copy(alpha = 0.55f),
                )
            } else {
                Modifier
            },
        )
        .clip(shape)
        .then(
            if (useBackdropBlur && hazeState != null) {
                Modifier.optimizedHazeEffect(
                    state = hazeState,
                    style = HazeStyle(
                        backgroundColor = tintColor.copy(alpha = (tintAlpha * 0.65f).coerceIn(0f, 1f)),
                        tints = listOf(HazeTint(tintColor.copy(alpha = (tintAlpha * 0.55f).coerceIn(0f, 1f)))),
                        blurRadius = blurRadius,
                        noiseFactor = 0.02f,
                        fallbackTint = HazeTint(tintColor.copy(alpha = tintAlpha.coerceIn(0f, 1f))),
                    ),
                ) {
                    inputScale = HazeInputScale.Fixed(0.32f)
                    canDrawArea = { true }
                }
            } else {
                Modifier.background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.09f),
                            tintColor.copy(alpha = (tintAlpha + 0.20f).coerceAtMost(0.86f)),
                        ),
                    ),
                )
            },
        )
        .border(width = borderWidth, brush = borderBrush, shape = shape)
}

/** Pre-tuned brighter crystal variant for primary controls like Play/Pause or active pills. */
@Stable
fun Modifier.liquidGlassHighlight(
    shape: Shape,
    hazeState: HazeState? = null,
    accent: Color = Color.White,
    reduceDynamicBlur: Boolean = false,
): Modifier = liquidGlass(
    shape = shape,
    hazeState = hazeState,
    blurRadius = 26.dp,
    tintColor = accent,
    tintAlpha = 0.20f,
    borderAlpha = 0.52f,
    borderWidth = 1.2.dp,
    elevation = 14.dp,
    reduceDynamicBlur = reduceDynamicBlur,
)
