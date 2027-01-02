package com.music.bitchord.desktop

import com.music.bitchord.data.settings.NowPlayingStyle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Visual theme options for Klyra 2.0 Windows desktop. */
internal enum class DesktopThemeMode(val label: String) {
    DARK("Dark"),
    AMOLED("AMOLED Black");

    companion object {
        fun fromStored(value: String?): DesktopThemeMode =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: DARK
    }
}

/**
 * The toggles read far from the Settings sheet that sets them.
 *
 * Klyra 2.0 defaults desktop to the refined Liquid Glass experience inspired by
 * BitChord-Desktop-Revived & BitChord-PC (keeping solid matte/AMOLED available).
 */
internal object DesktopAppearanceSettings {

    private fun flag(key: String, default: Boolean) =
        MutableStateFlow(DesktopPersistence().boolean(key, default))

    private val _reduceAnimation = flag(KEY_REDUCE_ANIMATION, false)
    private val _reduceDynamicBlur = flag(KEY_REDUCE_DYNAMIC_BLUR, false)
    private val _liquidGlass = flag(KEY_LIQUID_GLASS, true)
    private val _hideVolumeBar = flag(KEY_HIDE_VOLUME_BAR, false)
    private val _themeMode = MutableStateFlow(
        DesktopThemeMode.fromStored(DesktopPersistence().string(KEY_THEME_MODE, DesktopThemeMode.DARK.name)),
    )
    private val _nowPlayingStyle = MutableStateFlow(
        NowPlayingStyle.fromStored(
            DesktopPersistence().string(KEY_NOW_PLAYING_STYLE, NowPlayingStyle.LIQUID_GLASS.name),
        ),
    )
    private val _artworkAnimationIntensity = MutableStateFlow(
        (DesktopPersistence().string(KEY_ARTWORK_ANIMATION_INTENSITY, "1.0").toFloatOrNull() ?: 1f).coerceIn(0.25f, 1.4f),
    )

    val reduceAnimation: StateFlow<Boolean> = _reduceAnimation
    val reduceDynamicBlur: StateFlow<Boolean> = _reduceDynamicBlur
    val liquidGlass: StateFlow<Boolean> = _liquidGlass
    val hideVolumeBar: StateFlow<Boolean> = _hideVolumeBar
    val themeMode: StateFlow<DesktopThemeMode> = _themeMode
    val nowPlayingStyle: StateFlow<NowPlayingStyle> = _nowPlayingStyle
    val artworkAnimationIntensity: StateFlow<Float> = _artworkAnimationIntensity

    fun setReduceAnimation(value: Boolean) = write(KEY_REDUCE_ANIMATION, value, _reduceAnimation)
    fun setReduceDynamicBlur(value: Boolean) = write(KEY_REDUCE_DYNAMIC_BLUR, value, _reduceDynamicBlur)
    fun setLiquidGlass(value: Boolean) = write(KEY_LIQUID_GLASS, value, _liquidGlass)
    fun setHideVolumeBar(value: Boolean) = write(KEY_HIDE_VOLUME_BAR, value, _hideVolumeBar)

    fun setThemeMode(value: DesktopThemeMode) {
        DesktopPersistence().saveString(KEY_THEME_MODE, value.name)
        _themeMode.value = value
    }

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
    internal const val KEY_THEME_MODE = "theme_mode"
    internal const val KEY_NOW_PLAYING_STYLE = "now_playing_style"
    internal const val KEY_ARTWORK_ANIMATION_INTENSITY = "artwork_animation_intensity"
}
