package com.music.bitchord.desktop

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.bitchord.data.model.BrowseType
import com.music.bitchord.data.model.HomeShelf
import com.music.bitchord.data.model.ShelfItem
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.UiState
import com.music.bitchord.ui.icons.BitChordIcons
import java.time.LocalTime

internal val DesktopRoseAccent = Color(0xFFFB4A62)
internal val DesktopCardSurface = Color(0xFF1A1719)
internal val DesktopCardBorder = Color(0xFF282326)
internal val DesktopShellBg = Color(0xFF100E10)
internal val DesktopSidebarBg = Color(0xFF141214)

/**
 * Clean matte dark Home screen designed specifically for Windows desktop:
 * greeting, "Pick up where you left off" hero card, "Jump back in" 2-column grid,
 * circular "Artists" row, and the rest of the live home shelves below.
 */
@Composable
internal fun DesktopHomeScreen(
    state: UiState<List<HomeShelf>>,
    listState: LazyListState,
    history: List<Song>,
    currentSong: Song?,
    isPlaying: Boolean,
    progress: Float,
    positionMs: Long,
    durationMs: Long,
    loadingMore: Boolean,
    signedIn: Boolean,
    contentPadding: PaddingValues,
    onPlaySong: (Song) -> Unit,
    onTogglePlayPause: () -> Unit,
    onItemClick: (ShelfItem, String?) -> Unit,
    onItemMore: (Song) -> Unit,
    onOpenArtist: (browseId: String, name: String) -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
    onSignIn: () -> Unit,
) {
    val greeting = remember {
        when (LocalTime.now().hour) {
            in 5..11 -> "Good morning"
            in 12..17 -> "Good afternoon"
            else -> "Good evening"
        }
    }

    val shelves = (state as? UiState.Success)?.data.orEmpty()

    // Resume card source: active track first, otherwise most recent history song, otherwise first shelf song.
    val heroSong: Song? = remember(currentSong, history, shelves) {
        currentSong
            ?: history.firstOrNull()
            ?: shelves.asSequence().flatMap { it.items.asSequence() }
                .firstOrNull { it.videoId != null }?.toSong()
    }

    // "Jump back in" 2-column compact track grid (up to 6 distinct playable tracks).
    val jumpBackIn: List<Song> = remember(heroSong, history, shelves) {
        val seen = LinkedHashSet<String>()
        val result = ArrayList<Song>(6)
        fun add(song: Song) {
            if (result.size < 6 && seen.add(song.videoId)) result.add(song)
        }
        heroSong?.let(::add)
        history.forEach(::add)
        if (result.size < 6) {
            shelves.asSequence().flatMap { it.items.asSequence() }
                .filter { it.videoId != null }
                .forEach { add(it.toSong()) }
        }
        result
    }

    // Circular "Artists" row: pull artist browse items from home shelves, fallback to recent unique artists.
    val artistItems: List<ArtistCardData> = remember(shelves, history) {
        val seen = LinkedHashSet<String>()
        val fromShelves = shelves.asSequence().flatMap { it.items.asSequence() }
            .filter { item ->
                val id = item.browseId ?: return@filter false
                browseTypeOf(id) == BrowseType.ARTIST
            }
            .mapNotNull { item ->
                val key = item.title.lowercase().trim()
                if (key.isEmpty() || !seen.add(key)) null
                else ArtistCardData(item.title, item.thumbnailUrl, item.browseId)
            }
            .take(10)
            .toList()
        if (fromShelves.isNotEmpty()) fromShelves
        else history.asSequence()
            .filter { it.artist.isNotBlank() }
            .mapNotNull { song ->
                val primary = song.artist.substringBefore(',').substringBefore(" & ").trim()
                val key = primary.lowercase()
                if (key.isEmpty() || !seen.add(key)) null
                else ArtistCardData(primary, song.thumbnailUrl, song.artistId)
            }
            .take(8)
            .toList()
    }

    // Trigger next page fetch near the end of the feed.
    val shouldLoadMore = listState.layoutInfo.let { info ->
        val total = info.totalItemsCount
        val last = info.visibleItemsInfo.lastOrNull()?.index ?: 0
        total > 4 && last >= total - 3
    }
    LaunchedEffect(shouldLoadMore, loadingMore, state is UiState.Success) {
        if (shouldLoadMore && !loadingMore && state is UiState.Success) onLoadMore()
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 28.dp,
            end = 28.dp,
            top = 18.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(26.dp),
    ) {
        // Greeting + optional subtle sign-in nudge
        item(key = "greeting") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = greeting,
                    color = Color.White,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.8).sp,
                )
                if (!signedIn) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.08f))
                            .border(1.dp, DesktopCardBorder, RoundedCornerShape(50))
                            .clickable(onClick = onSignIn)
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                    ) {
                        Text(
                            text = "Sign in for personalized picks",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }
        }

        // "Pick up where you left off" hero card
        heroSong?.let { song ->
            item(key = "hero:${song.videoId}") {
                val isCurrentHero = currentSong?.videoId == song.videoId
                DesktopResumeHeroCard(
                    song = song,
                    isPlaying = isCurrentHero && isPlaying,
                    progress = if (isCurrentHero) progress else 0f,
                    positionMs = if (isCurrentHero) positionMs else 0L,
                    durationMs = if (isCurrentHero && durationMs > 0L) durationMs else parseDurationText(song.durationText),
                    onClick = {
                        if (isCurrentHero) onTogglePlayPause() else onPlaySong(song)
                    },
                )
            }
        }

        // "Jump back in" 2-column compact grid
        if (jumpBackIn.isNotEmpty()) {
            item(key = "jump-back-in") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Jump back in",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.3).sp,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        jumpBackIn.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                pair.forEach { song ->
                                    val active = currentSong?.videoId == song.videoId
                                    DesktopJumpBackInCard(
                                        song = song,
                                        active = active,
                                        onClick = { onPlaySong(song) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        // "Artists" circular avatar row
        if (artistItems.isNotEmpty()) {
            item(key = "artists-row") {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(
                        text = "Artists",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.3).sp,
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                        items(artistItems, key = { it.name }) { artist ->
                            Column(
                                modifier = Modifier
                                    .width(116.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(enabled = artist.browseId != null) {
                                        artist.browseId?.let { onOpenArtist(it, artist.name) }
                                    }
                                    .padding(vertical = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(104.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF231F22))
                                        .border(1.dp, DesktopCardBorder, CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (artist.artworkUrl != null) {
                                        DesktopArtwork(
                                            url = artist.artworkUrl,
                                            modifier = Modifier.fillMaxSize().clip(CircleShape),
                                            px = 220,
                                        )
                                    } else {
                                        Text(
                                            text = artist.name.take(1).uppercase(),
                                            color = Color.White.copy(alpha = 0.72f),
                                            fontSize = 30.sp,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                                Text(
                                    text = artist.name,
                                    color = Color.White.copy(alpha = 0.90f),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Loading / Error states for the live shelves
        when (state) {
            is UiState.Loading -> if (heroSong == null) {
                item(key = "loading") {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.dp,
                            color = DesktopRoseAccent,
                        )
                        Spacer(Modifier.width(12.dp))
                        Text("Loading your home feed…", color = DesktopSecondary, fontSize = 13.5.sp)
                    }
                }
            }
            is UiState.Error -> if (shelves.isEmpty()) {
                item(key = "error") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(DesktopCardSurface)
                            .border(1.dp, DesktopCardBorder, RoundedCornerShape(14.dp))
                            .padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("Couldn't load recommendations", color = Color.White, fontWeight = FontWeight.SemiBold)
                        Text(state.message, color = DesktopSecondary, fontSize = 12.5.sp)
                        Button(
                            onClick = onRetry,
                            colors = ButtonDefaults.buttonColors(containerColor = DesktopRoseAccent, contentColor = Color.White),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Retry")
                        }
                    }
                }
            }
            is UiState.Success -> {
                itemsIndexed(shelves, key = { idx, shelf -> "shelf:$idx:${shelf.title}" }) { _, shelf ->
                    val playableItems = shelf.items.filter { it.videoId != null || it.browseId != null }
                    if (playableItems.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = shelf.title,
                                color = Color.White,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.3).sp,
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                itemsIndexed(playableItems, key = { idx, item -> "sitem:$idx:${item.videoId ?: item.browseId}:${item.title}" }) { _, item ->
                                    DesktopHomeShelfCard(
                                        item = item,
                                        active = item.videoId != null && currentSong?.videoId == item.videoId,
                                        onClick = { onItemClick(item, shelf.title) },
                                    )
                                }
                            }
                        }
                    }
                }
                if (loadingMore) {
                    item(key = "loading-more") {
                        Box(Modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = DesktopRoseAccent)
                        }
                    }
                }
            }
        }
    }
}

private data class ArtistCardData(
    val name: String,
    val artworkUrl: String?,
    val browseId: String?,
)

@Composable
private fun DesktopResumeHeroCard(
    song: Song,
    isPlaying: Boolean,
    progress: Float,
    positionMs: Long,
    durationMs: Long,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(DesktopCardSurface)
            .border(1.dp, DesktopCardBorder, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        DesktopArtwork(
            url = song.thumbnailUrl,
            modifier = Modifier
                .size(86.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(Color(0xFF262225)),
            px = 200,
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = "Pick up where you left off",
                color = DesktopSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
            )
            Text(
                text = song.title,
                color = Color.White,
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                letterSpacing = (-0.4).sp,
            )
            Text(
                text = song.artist,
                color = Color.White.copy(alpha = 0.68f),
                fontSize = 13.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(3.5.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress.coerceIn(0f, 1f))
                            .height(3.5.dp)
                            .clip(CircleShape)
                            .background(Color.White),
                    )
                }
                Text(
                    text = if (durationMs > 0L) "${formatMmSs(positionMs)} / ${formatMmSs(durationMs)}" else "Ready to play",
                    color = DesktopSecondary,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                )
            }
        }
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(DesktopRoseAccent),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (isPlaying) "Pause" else "Play",
                tint = Color.White,
                modifier = Modifier.size(26.dp),
            )
        }
    }
}

@Composable
private fun DesktopJumpBackInCard(
    song: Song,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .height(62.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) Color(0xFF281D21) else DesktopCardSurface)
            .border(
                width = 1.dp,
                color = if (active) DesktopRoseAccent.copy(alpha = 0.45f) else DesktopCardBorder,
                shape = RoundedCornerShape(10.dp),
            )
            .desktopRowHover()
            .clickable(onClick = onClick)
            .padding(end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DesktopArtwork(
            url = song.thumbnailUrl,
            modifier = Modifier
                .size(62.dp)
                .clip(RoundedCornerShape(topStart = 9.dp, bottomStart = 9.dp))
                .background(Color(0xFF262225)),
            px = 140,
        )
        Column(
            modifier = Modifier.weight(1f).padding(start = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = song.title,
                color = if (active) DesktopRoseAccent else Color.White,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = song.artist,
                color = DesktopSecondary,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun DesktopHomeShelfCard(
    item: ShelfItem,
    active: Boolean,
    onClick: () -> Unit,
) {
    val isArtist = item.browseId?.let { browseTypeOf(it) == BrowseType.ARTIST } == true
    Column(
        modifier = Modifier
            .width(156.dp)
            .clip(RoundedCornerShape(12.dp))
            .desktopRowHover()
            .clickable(onClick = onClick)
            .padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(if (isArtist) CircleShape else RoundedCornerShape(10.dp))
                .background(DesktopCardSurface)
                .border(1.dp, if (active) DesktopRoseAccent.copy(alpha = 0.55f) else DesktopCardBorder, if (isArtist) CircleShape else RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
        ) {
            if (item.thumbnailUrl != null) {
                DesktopArtwork(item.thumbnailUrl, Modifier.fillMaxSize(), px = 320)
            } else {
                Icon(BitChordIcons.MusicNote, null, tint = DesktopSecondary, modifier = Modifier.size(32.dp))
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = item.title,
                color = if (active) DesktopRoseAccent else Color.White,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (item.subtitle.isNotBlank()) {
                Text(
                    text = item.subtitle,
                    color = DesktopSecondary,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private fun formatMmSs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    return "%d:%02d".format(totalSec / 60L, totalSec % 60L)
}

private fun parseDurationText(text: String?): Long {
    if (text.isNullOrBlank()) return 0L
    val parts = text.trim().split(":").mapNotNull { it.toLongOrNull() }
    return when (parts.size) {
        2 -> (parts[0] * 60L + parts[1]) * 1000L
        3 -> (parts[0] * 3600L + parts[1] * 60L + parts[2]) * 1000L
        else -> 0L
    }
}
