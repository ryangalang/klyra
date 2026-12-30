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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.music.bitchord.data.settings.NowPlayingStyle
import com.music.bitchord.ui.icons.BitChordIcons
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue
import kotlin.math.roundToInt

/**
 * Swipeable Now Playing Layout Picker with live phone-frame previews of the three layouts:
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
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var intensity by remember(currentIntensity) { mutableFloatStateOf(currentIntensity.coerceIn(0.25f, 1.4f)) }
    val selectedStyle = styles[pagerState.currentPage]
    val isCurrent = selectedStyle == currentStyle

    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val sheetBg = if (dark) Color(0xFF141418) else Color(0xFFF6F6F9)
    val onSheet = if (dark) Color.White else Color(0xFF121216)
    val muted = onSheet.copy(alpha = 0.62f)
    val pillTrack = if (dark) Color.White.copy(alpha = 0.07f) else Color.Black.copy(alpha = 0.06f)
    val pillBorder = if (dark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.08f)
    val accentPill = if (dark) Color.White else Color(0xFF121216)
    val onAccentPill = if (dark) Color(0xFF111115) else Color.White
    val activeFrameBorder = if (dark) Color.White.copy(alpha = 0.42f) else Color(0xFF121216).copy(alpha = 0.35f)
    val idleFrameBorder = if (dark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.10f)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBg,
        contentColor = onSheet,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .width(38.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(onSheet.copy(alpha = 0.22f)),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = "Now Playing Layout",
                    style = MaterialTheme.typography.titleLarge,
                    color = onSheet,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp,
                )
                Text(
                    text = "Choose how the full-screen player looks. Changes apply only when confirmed.",
                    style = MaterialTheme.typography.bodySmall,
                    color = muted,
                )
            }

            // Sleek segmented selector
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(pillTrack)
                    .border(1.dp, pillBorder, RoundedCornerShape(14.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                styles.forEachIndexed { idx, style ->
                    val active = pagerState.currentPage == idx
                    val bg by animateColorAsState(
                        targetValue = if (active) accentPill else Color.Transparent,
                        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMedium),
                        label = "seg-bg",
                    )
                    val fg by animateColorAsState(
                        targetValue = if (active) onAccentPill else muted,
                        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMedium),
                        label = "seg-fg",
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(bg)
                            .clickable {
                                scope.launch { pagerState.animateScrollToPage(idx) }
                            }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = style.shortLabel,
                            color = fg,
                            fontSize = 12.5.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                        )
                    }
                }
            }

            // Tall realistic phone-frame previews with smooth focus scaling
            HorizontalPager(
                state = pagerState,
                contentPadding = PaddingValues(horizontal = 82.dp),
                pageSpacing = 16.dp,
                modifier = Modifier.fillMaxWidth().height(344.dp),
            ) { page ->
                val style = styles[page]
                val distance = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction).absoluteValue
                val focus = (1f - distance.coerceIn(0f, 1f))
                val isSelected = page == pagerState.currentPage
                val appliedBadge = style == currentStyle

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val scale = 0.90f + 0.10f * focus
                            scaleX = scale
                            scaleY = scale
                            alpha = 0.55f + 0.45f * focus
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    // Phone bezel shell
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .aspectRatio(0.51f)
                            .shadow(
                                elevation = if (isSelected) 22.dp else 6.dp,
                                shape = RoundedCornerShape(30.dp),
                                ambientColor = Color.Black.copy(alpha = 0.55f),
                                spotColor = Color.Black.copy(alpha = 0.65f),
                            )
                            .clip(RoundedCornerShape(30.dp))
                            .background(Color(0xFF09090D))
                            .border(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) activeFrameBorder else idleFrameBorder,
                                shape = RoundedCornerShape(30.dp),
                            )
                            .padding(5.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(25.dp))
                                .background(Color(0xFF0A0B0F)),
                        ) {
                            when (style) {
                                NowPlayingStyle.LIQUID_GLASS -> OriginalMiniPreview(previewTitle, previewArtist, previewArtwork)
                                NowPlayingStyle.ART_ORBITAL -> ArtOrbitalMiniPreview(previewTitle, previewArtist, previewArtwork)
                                NowPlayingStyle.GIANT_MOON_VINYL -> GiantMoonMiniPreview(
                                    title = previewTitle,
                                    artist = previewArtist,
                                    artworkModel = previewArtwork,
                                    isPlaying = isSelected,
                                    reducedMotion = reducedMotion,
                                    intensity = intensity,
                                )
                            }
                            // Subtle top status pill indicator (phone handle)
                            Box(
                                Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = 6.dp)
                                    .width(34.dp)
                                    .height(6.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.55f)),
                            )
                            if (appliedBadge) {
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(top = 12.dp, end = 8.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.68f))
                                        .border(0.5.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                                        .padding(horizontal = 6.dp, vertical = 2.5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(9.dp))
                                    Text("Active", color = Color.White, fontSize = 7.5.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }

            // Title & description
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = selectedStyle.label,
                        color = onSheet,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.2).sp,
                    )
                    if (selectedStyle == NowPlayingStyle.LIQUID_GLASS) {
                        Text(
                            text = "DEFAULT",
                            color = muted,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(pillTrack)
                                .padding(horizontal = 5.dp, vertical = 2.dp),
                        )
                    }
                }
                Text(
                    text = selectedStyle.description,
                    color = muted,
                    fontSize = 12.5.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 16.sp,
                    maxLines = 2,
                )
            }

            if (selectedStyle == NowPlayingStyle.GIANT_MOON_VINYL) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(pillTrack)
                        .border(1.dp, pillBorder, RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(0.dp),
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Vinyl rotation speed", fontSize = 12.5.sp, fontWeight = FontWeight.Medium, color = onSheet)
                        Text("${(intensity * 100).roundToInt()}%", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = muted)
                    }
                    Slider(
                        value = intensity,
                        onValueChange = { intensity = it },
                        valueRange = 0.25f..1.4f,
                        colors = SliderDefaults.colors(
                            thumbColor = accentPill,
                            activeTrackColor = accentPill,
                            inactiveTrackColor = onSheet.copy(alpha = 0.16f),
                        ),
                        modifier = Modifier.height(28.dp),
                    )
                }
            }

            // Clean Cancel & Apply actions
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(pillTrack)
                        .border(1.dp, pillBorder, RoundedCornerShape(14.dp))
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Cancel",
                        color = onSheet.copy(alpha = 0.88f),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Button(
                    onClick = {
                        onApply(selectedStyle, intensity)
                        onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentPill,
                        contentColor = onAccentPill,
                    ),
                    modifier = Modifier.weight(1.35f).height(48.dp),
                ) {
                    Text(
                        text = if (isCurrent && selectedStyle != NowPlayingStyle.GIANT_MOON_VINYL) "Keep ${selectedStyle.shortLabel}" else "Apply ${selectedStyle.shortLabel}",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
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
            .background(Brush.verticalGradient(listOf(Color(0xFF2D2C3A), Color(0xFF15151C), Color(0xFF0C0C10))))
            .padding(horizontal = 12.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .shadow(10.dp, RoundedCornerShape(10.dp))
                .clip(RoundedCornerShape(10.dp))
                .background(Color.White.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            if (artworkModel != null) {
                AsyncImage(model = artworkModel, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                Icon(BitChordIcons.MusicNote, null, tint = Color.White.copy(alpha = 0.55f), modifier = Modifier.size(30.dp))
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(artist, color = Color.White.copy(alpha = 0.6f), fontSize = 8.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Icon(Icons.Rounded.FavoriteBorder, null, tint = Color.White.copy(alpha = 0.75f), modifier = Modifier.size(12.dp))
        }
        Spacer(Modifier.height(12.dp))
        Box(Modifier.fillMaxWidth().height(3.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.22f))) {
            Box(Modifier.fillMaxWidth(0.42f).fillMaxHeight().background(Color.White))
        }
        Spacer(Modifier.height(3.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("1:12", color = Color.White.copy(alpha = 0.48f), fontSize = 6.5.sp)
            Text("-2:18", color = Color.White.copy(alpha = 0.48f), fontSize = 6.5.sp)
        }
        Spacer(Modifier.weight(1f))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.SkipPrevious, null, tint = Color.White, modifier = Modifier.size(18.dp))
            Icon(Icons.Rounded.Pause, null, tint = Color.White, modifier = Modifier.size(26.dp))
            Icon(Icons.Rounded.SkipNext, null, tint = Color.White, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.height(12.dp))
        Box(Modifier.fillMaxWidth(0.85f).height(2.5.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.2f))) {
            Box(Modifier.fillMaxWidth(0.65f).fillMaxHeight().background(Color.White.copy(alpha = 0.8f)))
        }
        Spacer(Modifier.height(6.dp))
    }
}

@Composable
private fun ArtOrbitalMiniPreview(title: String, artist: String, artworkModel: Any?) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF090A0F)),
    ) {
        if (artworkModel != null) {
            AsyncImage(
                model = artworkModel,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().fillMaxHeight(0.72f),
            )
        } else {
            Box(
                Modifier.fillMaxWidth().fillMaxHeight(0.72f).background(
                    Brush.radialGradient(listOf(Color(0xFF564B7A), Color(0xFF1A1A28), Color(0xFF0B0C12))),
                ),
            )
        }
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0.0f to Color.Black.copy(alpha = 0.20f),
                    0.38f to Color.Transparent,
                    0.58f to Color(0xFF0B0C12).copy(alpha = 0.78f),
                    0.78f to Color(0xFF090A0F),
                ),
            ),
        )
        Text(
            text = "Playing from Library",
            color = Color.White.copy(alpha = 0.72f),
            fontSize = 6.5.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 18.dp),
        )
        Column(
            modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(horizontal = 10.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(title, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(artist, color = Color.White.copy(alpha = 0.62f), fontSize = 8.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(2.dp))
                    Text("Active lyric line ›", color = Color.White.copy(alpha = 0.8f), fontSize = 6.5.sp, maxLines = 1)
                    Box(Modifier.fillMaxWidth().height(16.dp)) {
                        Canvas(Modifier.fillMaxSize()) {
                            val count = 18
                            val step = size.width / count
                            for (i in 0 until count) {
                                val h = size.height * (0.28f + ((i * 37) % 66) / 100f)
                                drawLine(
                                    color = if (i < 7) Color.White else Color.White.copy(alpha = 0.28f),
                                    start = Offset(i * step + 1.5f, (size.height - h) / 2f),
                                    end = Offset(i * step + 1.5f, (size.height + h) / 2f),
                                    strokeWidth = 1.6.dp.toPx(),
                                    cap = StrokeCap.Round,
                                )
                            }
                        }
                    }
                }
                Box(Modifier.size(54.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        drawArc(
                            color = Color.White.copy(alpha = 0.16f),
                            startAngle = 135f,
                            sweepAngle = 270f,
                            useCenter = false,
                            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round),
                        )
                        drawArc(
                            color = Color(0xFFF5C97B),
                            startAngle = 135f,
                            sweepAngle = 185f,
                            useCenter = false,
                            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round),
                        )
                    }
                    Box(
                        Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.18f))
                            .border(1.dp, Color.White.copy(alpha = 0.45f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
            }
            // Mini bottom dock
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(12.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.12f)))
                Box(
                    Modifier
                        .height(12.dp)
                        .width(56.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f))
                        .border(0.5.dp, Color.White.copy(alpha = 0.18f), CircleShape),
                )
                Box(Modifier.size(12.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.12f)))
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
            .background(Brush.radialGradient(listOf(Color(0xFF393250), Color(0xFF14151E), Color(0xFF090A0E)))),
    ) {
        Text(
            text = "Playing from Library",
            color = Color.White.copy(alpha = 0.72f),
            fontSize = 6.5.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 18.dp),
        )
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
            modifier = Modifier.fillMaxWidth().fillMaxHeight(0.58f).padding(top = 24.dp),
        )
        Column(
            modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(horizontal = 10.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Column(Modifier.align(Alignment.End), horizontalAlignment = Alignment.End) {
                Text("Active lyric line", color = Color(0xFFF5C97B), fontSize = 7.5.sp, fontWeight = FontWeight.SemiBold)
                Text("Next line fades in", color = Color.White.copy(alpha = 0.45f), fontSize = 6.5.sp)
            }
            Spacer(Modifier.height(4.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(title, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(artist, color = Color.White.copy(alpha = 0.62f), fontSize = 8.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Icon(Icons.Rounded.FavoriteBorder, null, tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(11.dp))
            }
            Box(Modifier.fillMaxWidth().height(12.dp)) {
                Canvas(Modifier.fillMaxSize()) {
                    val count = 28
                    val step = size.width / count
                    for (i in 0 until count) {
                        val h = size.height * (0.30f + ((i * 29) % 64) / 100f)
                        drawLine(
                            color = if (i < 11) Color.White else Color.White.copy(alpha = 0.25f),
                            start = Offset(i * step + 1.2f, (size.height - h) / 2f),
                            end = Offset(i * step + 1.2f, (size.height + h) / 2f),
                            strokeWidth = 1.4.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Rounded.SkipPrevious, null, tint = Color.White, modifier = Modifier.size(11.dp))
                Box(
                    Modifier.size(20.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Pause, null, tint = Color.White, modifier = Modifier.size(12.dp))
                }
                Icon(Icons.Rounded.SkipNext, null, tint = Color.White, modifier = Modifier.size(11.dp))
                Box(
                    Modifier.weight(1f).height(8.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.14f)),
                ) {
                    Box(Modifier.fillMaxWidth(0.55f).fillMaxHeight().clip(CircleShape).background(Color.White.copy(alpha = 0.85f)))
                }
            }
            Spacer(Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.height(11.dp).width(54.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.12f)),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.size(11.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.12f)))
                    Box(Modifier.size(11.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.12f)))
                }
            }
        }
    }
}
