package com.music.bitchord.ui.player

import androidx.compose.runtime.Composable
import com.music.bitchord.data.settings.NowPlayingStyle

/**
 * Compatibility wrapper forwarding to [LayoutPickerSheet] so existing Settings
 * callers on Android and Windows automatically present the upgraded swipeable picker.
 */
@Composable
fun NowPlayingStylePickerSheet(
    currentStyle: NowPlayingStyle,
    currentIntensity: Float,
    darkTheme: Boolean,
    reducedMotion: Boolean,
    previewTitle: String = "Midnight Echoes",
    previewArtist: String = "Klyra Sessions",
    previewArtwork: Any? = null,
    onApply: (NowPlayingStyle, Float) -> Unit,
    onDismiss: () -> Unit,
) {
    LayoutPickerSheet(
        currentStyle = currentStyle,
        currentIntensity = currentIntensity,
        previewTitle = previewTitle,
        previewArtist = previewArtist,
        previewArtwork = previewArtwork,
        reducedMotion = reducedMotion,
        onApply = onApply,
        onDismiss = onDismiss,
    )
}
