package com.music.bitchord.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.bitchord.data.settings.NowPlayingStyle
import com.music.bitchord.ui.icons.BitChordIcons
import kotlin.math.roundToInt

/**
 * Shared Settings → Appearance → Now Playing picker with live animated preview.
 * Works identically on Android and Windows while keeping Liquid Glass as default.
 */
@OptIn(ExperimentalMaterial3Api::class)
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
    var selected by remember(currentStyle) { mutableStateOf(currentStyle) }
    var intensity by remember(currentIntensity) { mutableFloatStateOf(currentIntensity.coerceIn(0.25f, 1.4f)) }
    var previewPlaying by remember { mutableStateOf(true) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Now Playing Style", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        "Liquid Glass stays default. Lyrics & controls work identically in every style.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = { previewPlaying = !previewPlaying }) {
                    Icon(
                        imageVector = if (previewPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (previewPlaying) "Pause preview" else "Play preview",
                    )
                }
            }

            // Live animated preview stage
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.verticalGradient(
                            if (darkTheme) listOf(Color(0xFF232630), Color(0xFF101116))
                            else listOf(Color(0xFFEBECEF), Color(0xFFDDE0E8)),
                        ),
                    )
                    .padding(16.dp),
                contentAlignment = Alignment.Center,
            ) {
                when (selected) {
                    NowPlayingStyle.LIQUID_GLASS -> {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (darkTheme) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.80f),
                            modifier = Modifier
                                .size(144.dp)
                                .border(1.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(18.dp)),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = BitChordIcons.MusicNote,
                                    contentDescription = null,
                                    tint = if (darkTheme) Color.White.copy(alpha = 0.72f) else Color(0xFF222228),
                                    modifier = Modifier.size(48.dp),
                                )
                            }
                        }
                    }

                    NowPlayingStyle.VINYL_TURNTABLE -> {
                        VinylTurntableArtwork(
                            trackKey = "preview",
                            artworkModel = previewArtwork,
                            isPlaying = previewPlaying,
                            progress = 0.35f,
                            darkTheme = darkTheme,
                            reducedMotion = reducedMotion,
                            isForeground = true,
                            animationIntensity = intensity,
                            modifier = Modifier.height(178.dp),
                        )
                    }

                    NowPlayingStyle.CASSETTE_PLAYER -> {
                        CassettePlayerArtwork(
                            trackKey = "preview",
                            title = previewTitle,
                            artist = previewArtist,
                            artworkModel = previewArtwork,
                            isPlaying = previewPlaying,
                            progress = 0.42f,
                            darkTheme = darkTheme,
                            reducedMotion = reducedMotion,
                            isForeground = true,
                            animationIntensity = intensity,
                            modifier = Modifier.height(166.dp),
                        )
                    }
                }
            }

            // Style options (only the 3 approved styles: default Liquid Glass + Vinyl + Cassette)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                NowPlayingStyle.entries.forEach { option ->
                    val active = option == selected
                    val borderColor = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .border(if (active) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(16.dp))
                            .background(
                                if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                                else Color.Transparent,
                            )
                            .clickable { selected = option }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(option.label, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                            Text(
                                option.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (active) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Selected",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }

            // Animation intensity (meaningful for Vinyl & Cassette)
            if (selected != NowPlayingStyle.LIQUID_GLASS) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Animation intensity", fontWeight = FontWeight.Medium, fontSize = 14.sp)
                        Text("${(intensity * 100).roundToInt()}%", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Slider(
                        value = intensity,
                        onValueChange = { intensity = it },
                        valueRange = 0.25f..1.4f,
                    )
                }
            }

            Spacer(Modifier.height(2.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                    onClick = {
                        selected = NowPlayingStyle.LIQUID_GLASS
                        intensity = 1f
                        onApply(NowPlayingStyle.LIQUID_GLASS, 1f)
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Reset default")
                }
                Button(
                    onClick = {
                        onApply(selected, intensity)
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Apply style")
                }
            }
        }
    }
}
