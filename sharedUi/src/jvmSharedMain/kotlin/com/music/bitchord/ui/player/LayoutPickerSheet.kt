package com.music.bitchord.ui.player

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.music.bitchord.data.settings.NowPlayingStyle
import com.music.bitchord.ui.icons.BitChordIcons
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Swipeable Now Playing Layout Picker with live mini-previews of exactly three layouts:
 * 1. Original Klyra UI (Default)
 * 2. Art Mode – Orbital Thumb Hub
 * 3. Giant Moon Vinyl Mode
 *
 * Selection is only persisted when the user taps Apply.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LayoutPickerSheet(
    currentStyle: NowPlayingStyle,
    currentIntensity: Float,
    previewTitle: String = "Midnight Echoes",
    previewArtist: String = "Klyra Sessions",
    previewArtwork: Any? = null,
    reducedMotion: Boolean = false,
    onApply: (NowPlayingStyle, Float) -> Unit,
    onDismiss: () -> Unit,
) {
    val styles = remember { NowPlayingStyle.entries }
    val initialIndex = remember(currentStyle) { styles.indexOf(currentStyle).coerceAtLeast(0) }
    val pagerState = rememberPagerState(initialPage = initialIndex, pageCount = { styles.size })
    val scope = rememberCoroutineScope()
    var intensity by remember(currentIntensity) { mutableFloatStateOf(currentIntensity.coerceIn(0.25f, 1.4f)) }
    val selectedStyle = styles[pagerState.currentPage]

    // Keep preview playback alive for subtle vinyl motion
    var previewPlaying by remember { mutableStateOf(true) }
    LaunchedEffect(pagerState.currentPage) {
        previewPlaying = true
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF12141B),
        contentColor = Color.White,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Now Playing Layout",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Swipe to preview. Original Klyra UI remains the default.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.65f),
                )
            }

            // Segmented selector (exact 3 layouts)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(50))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                styles.forEachIndexed { idx, style ->
                    val active = pagerState.currentPage == idx
                    val bg by animateColorAsState(
                        targetValue = if (active) Color.White else Color.Transparent,
                        animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
                        label = "seg-bg",
                    )
                    val fg by animateColorAsState(
                        targetValue = if (active) Color(0xFF0E1016) else Color.White.copy(alpha = 0.78f),
                        animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
                        label = "seg-fg",
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(50))
                            .background(bg)
                            .clickable {
                                scope.launch { pagerState.animateScrollToPage(idx) }
                            }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = style.shortLabel,
                            color = fg,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    }
                }
            }

            // Swipeable live mini-previews
            HorizontalPager(
                state = pagerState,
                contentPadding = PaddingValues(horizontal = 36.dp),
                pageSpacing = 14.dp,
                modifier = Modifier.fillMaxWidth().height(256.dp),
            ) { page ->
                val style = styles[page]
                val isSelected = page == pagerState.currentPage
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(26.dp))
                        .background(Color(0xFF090A0F))
                        .border(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) Color.White.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(26.dp),
                        )
                        .padding(10.dp),
                ) {
                    when (style) {
                        NowPlayingStyle.LIQUID_GLASS -> OriginalMiniPreview(previewTitle, previewArtist, previewArtwork)
                        NowPlayingStyle.ART_ORBITAL -> ArtOrbitalMiniPreview(previewTitle, previewArtist, previewArtwork)
                        NowPlayingStyle.GIANT_MOON_VINYL -> GiantMoonMiniPreview(
                            title = previewTitle,
                            artist = previewArtist,
                            artworkModel = previewArtwork,
                            isPlaying = previewPlaying && isSelected,
                            reducedMotion = reducedMotion,
                            intensity = intensity,
                        )
                    }
                }
            }

            // Selected layout caption
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = selectedStyle.label,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = selectedStyle.description,
                    color = Color.White.copy(alpha = 0.65f),
                    fontSize = 12.sp,
                    maxLines = 2,
                )
            }

            if (selectedStyle == NowPlayingStyle.GIANT_MOON_VINYL) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Vinyl rotation speed", fontSize = 13.sp, color = Color.White.copy(alpha = 0.85f))
                        Text("${(intensity * 100).roundToInt()}%", fontSize = 12.sp, color = Color.White.copy(alpha = 0.6f))
                    }
                    Slider(
                        value = intensity,
                        onValueChange = { intensity = it },
                        valueRange = 0.25f..1.4f,
                    )
                }
            }

            // Cancel & Apply confirmation buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Cancel", color = Color.White.copy(alpha = 0.85f))
                }
                Button(
                    onClick = {
                        onApply(selectedStyle, intensity)
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Apply")
                }
            }
        }
    }
}

@Composable
private fun OriginalMiniPreview(title: String, artist: String, artworkModel: Any?) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF282B3A), Color(0xFF0E0F14))))
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.width(26.dp).height(3.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.35f)))
        Spacer(Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth(0.78f)
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            if (artworkModel != null) {
                AsyncImage(model = artworkModel, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                Icon(BitChordIcons.MusicNote, null, tint = Color.White.copy(alpha = 0.65f), modifier = Modifier.size(34.dp))
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(title, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(artist, color = Color.White.copy(alpha = 0.6f), fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth().height(3.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.25f))) {
            Box(Modifier.fillMaxWidth(0.45f).fillMaxHeight().background(Color.White))
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(14.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.25f)))
            Icon(Icons.Rounded.Pause, null, tint = Color.White, modifier = Modifier.size(20.dp))
            Box(Modifier.size(14.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.25f)))
        }
    }
}

@Composable
private fun ArtOrbitalMiniPreview(title: String, artist: String, artworkModel: Any?) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF0A0B10)),
    ) {
        if (artworkModel != null) {
            AsyncImage(model = artworkModel, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxWidth().fillMaxHeight(0.75f))
        } else {
            Box(Modifier.fillMaxWidth().fillMaxHeight(0.75f).background(Brush.radialGradient(listOf(Color(0xFF4B4469), Color(0xFF151822)))))
        }
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0.0f to Color.Transparent,
                    0.45f to Color(0xFF0A0C12).copy(alpha = 0.65f),
                    0.80f to Color(0xFF090B10).copy(alpha = 0.96f),
                ),
            ),
        )
        Row(
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(artist, color = Color.White.copy(alpha = 0.65f), fontSize = 9.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Box(Modifier.fillMaxWidth(0.88f).height(14.dp)) {
                    Canvas(Modifier.fillMaxSize()) {
                        val count = 18
                        val step = size.width / count
                        for (i in 0 until count) {
                            val h = size.height * (0.35f + ((i * 37) % 60) / 100f)
                            drawLine(
                                color = if (i < 8) Color.White else Color.White.copy(alpha = 0.30f),
                                start = Offset(i * step + 2f, (size.height - h) / 2f),
                                end = Offset(i * step + 2f, (size.height + h) / 2f),
                                strokeWidth = 2.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                        }
                    }
                }
            }
            Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    drawArc(
                        color = Color.White.copy(alpha = 0.2f),
                        startAngle = 135f,
                        sweepAngle = 270f,
                        useCenter = false,
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                    )
                    drawArc(
                        color = Color(0xFFF5C97B),
                        startAngle = 135f,
                        sweepAngle = 195f,
                        useCenter = false,
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
                Box(
                    Modifier.size(34.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.2f))
                        .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun GiantMoonMiniPreview(
    title: String,
    artist: String,
    artworkModel: Any?,
    isPlaying: Boolean,
    reducedMotion: Boolean,
    intensity: Float,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.radialGradient(listOf(Color(0xFF3E3554), Color(0xFF0A0B10)))),
    ) {
        VinylRecordComponent(
            trackKey = "preview-moon",
            artworkModel = artworkModel,
            isPlaying = isPlaying,
            progress = 0.35f,
            isForeground = true,
            reducedMotion = reducedMotion,
            animationIntensity = intensity,
            hazeState = null,
            reduceDynamicBlur = true,
            modifier = Modifier.fillMaxWidth().fillMaxHeight(0.68f).padding(top = 6.dp),
        )
        Column(
            modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = "Active lyric line",
                color = Color(0xFFF5C97B),
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.align(Alignment.End),
            )
            Text(title, color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(artist, color = Color.White.copy(alpha = 0.65f), fontSize = 9.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(2.dp))
            Box(Modifier.fillMaxWidth().height(10.dp)) {
                Canvas(Modifier.fillMaxSize()) {
                    val count = 26
                    val step = size.width / count
                    for (i in 0 until count) {
                        val h = size.height * (0.35f + ((i * 29) % 60) / 100f)
                        drawLine(
                            color = if (i < 11) Color.White else Color.White.copy(alpha = 0.28f),
                            start = Offset(i * step + 2f, (size.height - h) / 2f),
                            end = Offset(i * step + 2f, (size.height + h) / 2f),
                            strokeWidth = 1.8.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    }
                }
            }
        }
    }
}
