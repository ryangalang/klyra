package com.music.bitchord.desktop

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.bitchord.data.model.Song

/** What the column beside the page is showing. */
internal enum class DesktopSidePanel { LYRICS, QUEUE }

/**
 * Right-hand matte dark sidebar for Queue and Lyrics beside the page.
 */
@Composable
internal fun DesktopSidePanelColumn(
    width: Dp = 304.dp,
    panel: DesktopSidePanel?,
    onClose: () -> Unit,
    content: @Composable (DesktopSidePanel) -> Unit,
) {
    var shown by remember { mutableStateOf(panel) }
    val reduceMotion by DesktopAppearanceSettings.reduceAnimation.collectAsState()
    val liquidGlass by DesktopAppearanceSettings.liquidGlass.collectAsState()
    val slideMs = if (reduceMotion) 0 else SLIDE_MS
    val crossfadeMs = if (reduceMotion) 0 else CROSSFADE_MS
    if (panel != null) shown = panel

    AnimatedVisibility(
        visible = panel != null,
        enter = expandHorizontally(tween(slideMs, easing = FastOutSlowInEasing), expandFrom = Alignment.Start) +
            fadeIn(tween(slideMs)),
        exit = shrinkHorizontally(tween(slideMs, easing = FastOutSlowInEasing), shrinkTowards = Alignment.Start) +
            fadeOut(tween(slideMs / 2)),
    ) {
        Row(Modifier.width(width).fillMaxHeight()) {
            Box(Modifier.width(1.dp).fillMaxHeight().background(DesktopCardBorder))
            Crossfade(
                targetState = shown ?: return@Row,
                animationSpec = tween(crossfadeMs),
                label = "sidePanel",
            ) { which ->
                Box(
                    Modifier
                        .fillMaxSize()
                        .then(
                            if (liquidGlass && which == DesktopSidePanel.QUEUE) Modifier.desktopChromeGlass()
                            else Modifier.background(DesktopSidebarBg),
                        ),
                ) {
                    Column(Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(HEADER_HEIGHT)
                                .padding(start = 16.dp, end = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (which == DesktopSidePanel.LYRICS) DesktopStrings["lyrics", "Lyrics"] else "Queue",
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                            )
                            DesktopToolbarButton(onClick = onClose, size = 28.dp) {
                                Icon(
                                    Icons.Rounded.Close,
                                    DesktopStrings["close", "Close"],
                                    tint = DesktopSecondary,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(
                                    start = if (which == DesktopSidePanel.LYRICS) 16.dp else 12.dp,
                                    end = if (which == DesktopSidePanel.LYRICS) 16.dp else 12.dp,
                                    bottom = 12.dp,
                                ),
                        ) {
                            content(which)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Clean Queue panel matching the Klyra desktop shell:
 * Now playing row, Autoplay toggle switch, and upcoming queue items.
 */
@Composable
internal fun DesktopQueuePanel(
    queue: List<Song>,
    queueIndex: Int,
    autoplayEnabled: Boolean,
    onAutoplayChange: (Boolean) -> Unit,
    onJumpTo: (Int) -> Unit,
    onRemove: (Int) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val current = queue.getOrNull(queueIndex)
    val upcoming = remember(queue, queueIndex) {
        if (queueIndex in queue.indices) queue.drop(queueIndex + 1) else queue
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (current != null) {
            item(key = "now-playing-label") {
                Text(
                    text = "Now playing",
                    color = DesktopSecondary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                )
            }
            item(key = "now-playing-item") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(9.dp))
                        .background(Color(0xFF211C1E))
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DesktopArtwork(
                        url = current.thumbnailUrl,
                        modifier = Modifier.size(40.dp).clip(RoundedCornerShape(6.dp)),
                        px = 96,
                    )
                    Column(Modifier.weight(1f).padding(start = 10.dp)) {
                        Text(
                            text = current.title,
                            color = DesktopRoseAccent,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = current.artist,
                            color = DesktopSecondary,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        // Autoplay row with rose toggle switch
        item(key = "autoplay-toggle") {
            Column(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 6.dp)) {
                HorizontalDivider(color = DesktopCardBorder)
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = "Autoplay",
                            color = Color.White,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "Similar songs when your queue ends",
                            color = DesktopSecondary,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Switch(
                        checked = autoplayEnabled,
                        onCheckedChange = onAutoplayChange,
                        colors = SwitchDefaults.colors(
                            checkedTrackColor = DesktopRoseAccent,
                            checkedThumbColor = Color.White,
                            checkedBorderColor = Color.Transparent,
                            uncheckedTrackColor = Color.White.copy(alpha = 0.14f),
                            uncheckedThumbColor = Color.White.copy(alpha = 0.72f),
                            uncheckedBorderColor = Color.Transparent,
                        ),
                        modifier = Modifier.scale(0.80f),
                    )
                }
                Spacer(Modifier.height(8.dp))
                HorizontalDivider(color = DesktopCardBorder)
            }
        }

        if (upcoming.isNotEmpty()) {
            item(key = "up-next-header") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Next up",
                        color = DesktopSecondary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "Clear",
                        color = DesktopSecondary.copy(alpha = 0.8f),
                        fontSize = 11.5.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onClear)
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
            itemsIndexed(
                upcoming,
                key = { idx, song -> "up:$idx:${song.videoId}" },
            ) { idx, song ->
                val actualIndex = if (queueIndex in queue.indices) queueIndex + 1 + idx else idx
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .desktopRowHover()
                        .clickable { onJumpTo(actualIndex) }
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DesktopArtwork(
                        url = song.thumbnailUrl,
                        modifier = Modifier.size(38.dp).clip(RoundedCornerShape(6.dp)),
                        px = 96,
                    )
                    Column(Modifier.weight(1f).padding(start = 10.dp)) {
                        Text(
                            text = song.title,
                            color = Color.White,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (song.fromAutoplay) "${song.artist} · Autoplay" else song.artist,
                            color = DesktopSecondary,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    DesktopToolbarButton(onClick = { onRemove(actualIndex) }, size = 24.dp) {
                        Icon(Icons.Rounded.Close, "Remove", tint = DesktopSecondary.copy(alpha = 0.65f), modifier = Modifier.size(14.dp))
                    }
                }
            }
        } else if (current == null) {
            item(key = "queue-empty") {
                Text(
                    text = "Play something to start your queue.",
                    color = DesktopSecondary,
                    fontSize = 12.5.sp,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 18.dp),
                )
            }
        }
    }
}

private val HEADER_HEIGHT = 48.dp
private const val SLIDE_MS = 220
private const val CROSSFADE_MS = 150
