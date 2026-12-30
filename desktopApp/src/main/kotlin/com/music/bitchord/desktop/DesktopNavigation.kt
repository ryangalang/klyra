package com.music.bitchord.desktop

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.bitchord.data.model.ShelfItem
import com.music.bitchord.ui.icons.BitChordIcons

/**
 * Clean matte dark desktop sidebar matching the Klyra Windows shell:
 * logo mark, primary navigation, divider, Playlists (+), Liked songs, Downloaded, and user playlists.
 */
@Composable
internal fun DesktopSidebar(
    compact: Boolean,
    destination: DesktopDestination,
    settingsOpen: Boolean,
    replayOpen: Boolean,
    likedCount: Int,
    downloadedCount: Int,
    accountPlaylists: List<ShelfItem>,
    localPlaylists: List<DesktopPlaylist>,
    openedCollectionId: String?,
    onDestinationSelected: (DesktopDestination) -> Unit,
    onOpenAccountPlaylist: (ShelfItem) -> Unit,
    onOpenLocalPlaylist: (DesktopPlaylist) -> Unit,
    onOpenLikedSongs: () -> Unit,
    onNewPlaylist: () -> Unit,
    onOpenReplay: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val reduced by DesktopAppearanceSettings.reduceAnimation.collectAsState()
    val liquidGlass by DesktopAppearanceSettings.liquidGlass.collectAsState()
    val sidebarWidth by animateDpAsState(
        if (compact) 72.dp else 236.dp,
        animationSpec = tween(if (reduced) 0 else 180),
        label = "sidebarWidth",
    )
    val queued by DesktopDownloadQueue.active.collectAsState()

    Row(Modifier.width(sidebarWidth).fillMaxHeight()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .then(
                    if (liquidGlass) Modifier.desktopChromeGlass()
                    else Modifier.background(DesktopSidebarBg),
                )
                .padding(horizontal = if (compact) 8.dp else 12.dp, vertical = 14.dp),
        ) {
            // Brand header (click toggles compact/expanded)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .desktopRowHover()
                    .clickable(role = Role.Button, onClickLabel = if (compact) "Expand sidebar" else "Collapse sidebar") {
                        DesktopSidebarSettings.set(
                            if (compact) DesktopSidebarMode.EXPANDED else DesktopSidebarMode.COLLAPSED,
                        )
                    }
                    .padding(horizontal = if (compact) 6.dp else 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (compact) Arrangement.Center else Arrangement.Start,
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(DesktopRoseAccent),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "K",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Black,
                    )
                }
                if (!compact) {
                    Text(
                        text = "Klyra",
                        modifier = Modifier.padding(start = 10.dp),
                        color = Color.White,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.5).sp,
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Primary navigation
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                NavigationItem(
                    icon = BitChordIcons.Home,
                    label = "Home",
                    selected = !settingsOpen && !replayOpen && destination == DesktopDestination.LISTEN_NOW && openedCollectionId == null,
                    compact = compact,
                ) { onDestinationSelected(DesktopDestination.LISTEN_NOW) }

                NavigationItem(
                    icon = BitChordIcons.Explore,
                    label = "Explore",
                    selected = !settingsOpen && !replayOpen && destination == DesktopDestination.EXPLORE,
                    compact = compact,
                ) { onDestinationSelected(DesktopDestination.EXPLORE) }

                NavigationItem(
                    icon = BitChordIcons.Library,
                    label = "Library",
                    selected = !settingsOpen && !replayOpen && destination == DesktopDestination.LIBRARY,
                    compact = compact,
                ) { onDestinationSelected(DesktopDestination.LIBRARY) }

                NavigationItem(
                    icon = Icons.Rounded.Folder,
                    label = "Local files",
                    selected = !settingsOpen && !replayOpen && destination == DesktopDestination.LOCAL_MUSIC,
                    compact = compact,
                ) { onDestinationSelected(DesktopDestination.LOCAL_MUSIC) }

                NavigationItem(
                    icon = Icons.Rounded.BarChart,
                    label = "Stats",
                    selected = !settingsOpen && replayOpen,
                    compact = compact,
                    onClick = onOpenReplay,
                )

                NavigationItem(
                    icon = Icons.Rounded.Settings,
                    label = "Settings",
                    selected = settingsOpen,
                    compact = compact,
                    onClick = onOpenSettings,
                )
            }

            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = DesktopCardBorder)
            Spacer(Modifier.height(12.dp))

            if (!compact) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Playlists",
                        color = DesktopSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .desktopRowHover()
                            .clickable(onClick = onNewPlaylist),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Add, "New playlist", tint = DesktopSecondary, modifier = Modifier.size(17.dp))
                    }
                }
                Spacer(Modifier.height(6.dp))
            }

            // Scrollable pinned collections & playlists
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (!compact) {
                    item(key = "liked-songs") {
                        QuickPlaylistRow(
                            title = "Liked songs",
                            subtitle = if (likedCount == 1) "1 song" else "$likedCount songs",
                            icon = Icons.Rounded.Favorite,
                            iconBg = Color(0xFF341820),
                            iconTint = DesktopRoseAccent,
                            selected = !settingsOpen && !replayOpen && openedCollectionId == "LM",
                            onClick = onOpenLikedSongs,
                        )
                    }
                    item(key = "downloaded") {
                        QuickPlaylistRow(
                            title = "Downloaded",
                            subtitle = when {
                                queued.isNotEmpty() -> "${queued.size} downloading…"
                                downloadedCount == 1 -> "1 song · plays offline"
                                else -> "$downloadedCount songs · plays offline"
                            },
                            icon = Icons.Rounded.Download,
                            iconBg = Color(0xFF232023),
                            iconTint = Color.White.copy(alpha = 0.78f),
                            selected = !settingsOpen && !replayOpen && destination == DesktopDestination.DOWNLOADS,
                            onClick = { onDestinationSelected(DesktopDestination.DOWNLOADS) },
                        )
                    }
                    item(key = "playlists-spacer") { Spacer(Modifier.height(6.dp)) }
                    itemsIndexed(
                        localPlaylists,
                        key = { _, item -> "local:${item.id}" },
                    ) { _, playlist ->
                        PlaylistItem(
                            title = playlist.title,
                            subtitle = "${playlist.songs.size} songs",
                            artwork = playlist.songs.firstOrNull()?.thumbnailUrl,
                            selected = !settingsOpen && !replayOpen && openedCollectionId == playlist.id,
                        ) { onOpenLocalPlaylist(playlist) }
                    }
                    itemsIndexed(
                        accountPlaylists.filterNot { it.browseId == "LM" },
                        key = { index, item -> "account:$index:${item.browseId}" },
                    ) { _, playlist ->
                        PlaylistItem(
                            title = playlist.title,
                            subtitle = "Playlist",
                            artwork = playlist.thumbnailUrl,
                            selected = !settingsOpen && !replayOpen && openedCollectionId == playlist.browseId,
                        ) { onOpenAccountPlaylist(playlist) }
                    }
                    if (accountPlaylists.isEmpty() && localPlaylists.isEmpty()) {
                        item(key = "empty-playlists") {
                            Text(
                                text = "Create a playlist with + above.",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                color = DesktopSecondary.copy(alpha = 0.75f),
                                fontSize = 12.sp,
                            )
                        }
                    }
                } else {
                    item(key = "compact-downloads") {
                        NavigationItem(
                            icon = Icons.Rounded.Download,
                            label = "Downloads",
                            selected = !settingsOpen && !replayOpen && destination == DesktopDestination.DOWNLOADS,
                            compact = true,
                        ) { onDestinationSelected(DesktopDestination.DOWNLOADS) }
                    }
                    item(key = "compact-search") {
                        NavigationItem(
                            icon = BitChordIcons.Search,
                            label = "Search",
                            selected = !settingsOpen && !replayOpen && destination == DesktopDestination.SEARCH,
                            compact = true,
                        ) { onDestinationSelected(DesktopDestination.SEARCH) }
                    }
                }
            }
        }
        Box(Modifier.width(1.dp).fillMaxHeight().background(DesktopCardBorder))
    }
}

@Composable
private fun NavigationItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(9.dp)
    val ink = if (selected) Color.White else Color.White.copy(alpha = 0.65f)
    val modifier = Modifier
        .fillMaxWidth()
        .clip(shape)
        .background(if (selected) Color.White.copy(alpha = 0.08f) else Color.Transparent)
        .desktopRowHover()
        .selectable(selected, role = Role.Tab, onClick = onClick)
        .padding(horizontal = if (compact) 0.dp else 10.dp, vertical = 9.dp)
    if (compact) {
        Box(modifier, contentAlignment = Alignment.Center) {
            Icon(icon, label, Modifier.size(20.dp), tint = ink)
        }
    } else {
        Row(modifier, verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, Modifier.size(19.dp), tint = ink)
            Spacer(Modifier.width(12.dp))
            Text(
                text = label,
                color = ink,
                style = MaterialTheme.typography.bodyMedium,
                fontSize = 13.5.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun QuickPlaylistRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) Color.White.copy(alpha = 0.08f) else Color.Transparent)
            .desktopRowHover()
            .selectable(selected, role = Role.Tab, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(iconBg)
                .border(1.dp, DesktopCardBorder, RoundedCornerShape(7.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = iconTint, modifier = Modifier.size(18.dp))
        }
        Column(Modifier.weight(1f).padding(start = 10.dp), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                color = DesktopSecondary,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PlaylistItem(
    title: String,
    subtitle: String,
    artwork: String?,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) Color.White.copy(alpha = 0.08f) else Color.Transparent)
            .desktopRowHover()
            .selectable(selected, role = Role.Tab, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (artwork != null) {
            DesktopArtwork(artwork, Modifier.size(38.dp).clip(RoundedCornerShape(7.dp)), px = 96)
        } else {
            Box(
                Modifier.size(38.dp).clip(RoundedCornerShape(7.dp)).background(Color(0xFF232023)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.AutoMirrored.Rounded.PlaylistPlay, null, tint = DesktopSecondary, modifier = Modifier.size(18.dp))
            }
        }
        Column(Modifier.weight(1f).padding(start = 10.dp), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                color = DesktopSecondary,
                fontSize = 11.sp,
                maxLines = 1,
            )
        }
    }
}
