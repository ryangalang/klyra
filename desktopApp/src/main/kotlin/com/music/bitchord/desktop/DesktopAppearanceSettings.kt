package com.music.bitchord.desktop

import com.music.bitchord.data.settings.NowPlayingStyle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * The toggles read far from the Settings sheet that sets them.
 *
 * Mirrors Android's `AppSettings` for these few: a composable deep in the player or the lyrics
 * pane can collect one without it being threaded down through every caller.
 */
internal object DesktopAppearanceSettings {

    private fun flag(key: String, default: Boolean) =
        MutableStateFlow(DesktopPersistence().boolean(key, default))

    private val _reduceAnimation = flag(KEY_REDUCE_ANIMATION, false)
    private val _reduceDynamicBlur = flag(KEY_REDUCE_DYNAMIC_BLUR, false)
    private val _liquidGlass = flag(KEY_LIQUID_GLASS, false)
    private val _hideVolumeBar = flag(KEY_HIDE_VOLUME_BAR, false)
    private val _nowPlayingStyle = MutableStateFlow(
        runCatching {
            NowPlayingStyle.valueOf(DesktopPersistence().string(KEY_NOW_PLAYING_STYLE, NowPlayingStyle.LIQUID_GLASS.name))
        }.getOrDefault(NowPlayingStyle.LIQUID_GLASS),
    )
    private val _artworkAnimationIntensity = MutableStateFlow(
        (DesktopPersistence().string(KEY_ARTWORK_ANIMATION_INTENSITY, "1.0").toFloatOrNull() ?: 1f).coerceIn(0.25f, 1.4f),
    )

    /** Freezes the main player's gradient instead of drifting. */
    val reduceAnimation: StateFlow<Boolean> = _reduceAnimation

    /** Swaps frosted glass for solid fills across the app. */
    val reduceDynamicBlur: StateFlow<Boolean> = _reduceDynamicBlur

    /** Android-inspired translucency on navigation and transport; never changes playback. */
    val liquidGlass: StateFlow<Boolean> = _liquidGlass

    /** Removes the volume slider from the main player. */
    val hideVolumeBar: StateFlow<Boolean> = _hideVolumeBar

    /** Default Liquid Glass or optional Vinyl Turntable / Cassette Player artwork style. */
    val nowPlayingStyle: StateFlow<NowPlayingStyle> = _nowPlayingStyle

    /** Animation speed multiplier for Vinyl & Cassette artwork modes. */
    val artworkAnimationIntensity: StateFlow<Float> = _artworkAnimationIntensity

    /** Whether the lyrics pane carries its own log console. */

    fun setReduceAnimation(value: Boolean) = write(KEY_REDUCE_ANIMATION, value, _reduceAnimation)

    fun setReduceDynamicBlur(value: Boolean) = write(KEY_REDUCE_DYNAMIC_BLUR, value, _reduceDynamicBlur)

    fun setLiquidGlass(value: Boolean) = write(KEY_LIQUID_GLASS, value, _liquidGlass)

    fun setHideVolumeBar(value: Boolean) = write(KEY_HIDE_VOLUME_BAR, value, _hideVolumeBar)

    fun setNowPlayingStyle(value: NowPlayingStyle) {
        DesktopPersistence().saveString(KEY_NOW_PLAYING_STYLE, value.name)
        _nowPlayingStyle.value = value
    }

    fun setArtworkAnimationIntensity(value: Float) {
        val clamped = value.coerceIn(0.25f, 1.4f)
        DesktopPersistence().saveString(KEY_ARTWORK_ANIMATION_INTENSITY, clamped.toString())
        _artworkAnimationIntensity.value = clamped
    }


    private fun write(key: String, value: Boolean, into: MutableStateFlow<Boolean>) {
        DesktopPersistence().saveBoolean(key, value)
        into.value = value
    }

    internal const val KEY_REDUCE_ANIMATION = "reduce_animation"
    internal const val KEY_REDUCE_DYNAMIC_BLUR = "reduce_dynamic_blur"
    internal const val KEY_LIQUID_GLASS = "liquid_glass"
    internal const val KEY_HIDE_VOLUME_BAR = "hide_volume_bar"
    internal const val KEY_NOW_PLAYING_STYLE = "now_playing_style"
    internal const val KEY_ARTWORK_ANIMATION_INTENSITY = "artwork_animation_intensity"
}
