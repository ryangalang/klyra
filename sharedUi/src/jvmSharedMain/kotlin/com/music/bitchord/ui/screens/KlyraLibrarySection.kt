package com.music.bitchord.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.klyra.shared.*
import com.music.bitchord.data.library.LibraryTrackMeta
import com.music.bitchord.data.library.SearchFilterCriteria
import com.music.bitchord.data.library.SmartPlaylistEvaluator
import com.music.bitchord.data.library.SmartPlaylistKind
import com.music.bitchord.data.model.ShelfItem
import java.util.UUID

@Composable
fun KlyraLibrarySection(onPlay: (ShelfItem) -> Unit, onDownload: ((List<com.music.bitchord.data.model.Song>, String, String) -> Unit)? = null) {
    val state by KlyraAccount.state.collectAsStateWithLifecycle()
    val tracks = remember(state.records) { state.records.filter { it.kind == "track" }.mapNotNull { runCatching { JsonCodec.decodeFromString<Track>(it.payload) }.getOrNull() }.associateBy { it.id } }
    val favorites = remember(state.records, tracks) {
        state.records.filter { it.kind == "like" }.mapNotNull { tracks[it.payload] }
    }
    val playlists = remember(state.records) {
        state.records.filter { it.kind == "playlist" }.mapNotNull { runCatching { JsonCodec.decodeFromString<Playlist>(it.payload) }.getOrNull() }
    }
    var create by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var opened by remember { mutableStateOf<String?>(null) }
    var rename by remember { mutableStateOf<Playlist?>(null) }
    var remove by remember { mutableStateOf<Playlist?>(null) }
    var newName by remember { mutableStateOf("") }
    var selectedSmart by remember { mutableStateOf<SmartPlaylistKind?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var showDuplicates by remember { mutableStateOf(false) }

    val trackMetas = remember(state.records, tracks, favorites) {
        val favIds = favorites.map { it.id }.toSet()
        val playCounts = mutableMapOf<String, Int>()
        val monthMs = mutableMapOf<String, Long>()
        state.records.filter { it.kind == "event" }.forEach { rec ->
            runCatching { JsonCodec.decodeFromString<ListeningEvent>(rec.payload) }.getOrNull()?.let { ev ->
                playCounts[ev.track.id] = (playCounts[ev.track.id] ?: 0) + 1
                monthMs[ev.track.id] = (monthMs[ev.track.id] ?: 0L) + ev.listenedMs
            }
        }
        tracks.values.map { t ->
            LibraryTrackMeta(
                id = t.id,
                title = t.title,
                artist = t.artist,
                album = t.album,
                genre = t.genre,
                durationMs = t.durationMs,
                playCount = playCounts[t.id] ?: 0,
                monthPlayMs = monthMs[t.id] ?: 0L,
                liked = t.id in favIds,
                downloaded = t.source == Source.LOCAL,
                lossless = t.source == Source.LOCAL && t.uri?.let { u -> u.endsWith(".flac", true) || u.endsWith(".wav", true) || u.endsWith(".alac", true) } == true,
                source = t.source.name.lowercase(),
            )
        }
    }
    val smartResults = remember(selectedSmart, trackMetas) {
        selectedSmart?.let { SmartPlaylistEvaluator.evaluate(it, trackMetas) }.orEmpty()
    }
    val duplicateGroups = remember(showDuplicates, trackMetas) {
        if (showDuplicates) SmartPlaylistEvaluator.findDuplicates(trackMetas) else emptyList()
    }
    val filteredFavorites = remember(favorites, searchQuery, trackMetas) {
        if (searchQuery.isBlank()) favorites
        else {
            val ids = SmartPlaylistEvaluator.filter(trackMetas, SearchFilterCriteria(query = searchQuery)).map { it.id }.toSet()
            favorites.filter { it.id in ids }
        }
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Your Klyra library", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
            TextButton({ create = !create }) { Text("New playlist") }
        }
        if (create) {
            OutlinedTextField(title, { title = it }, label = { Text("Playlist name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Button({ KlyraAccount.savePlaylist(Playlist(UUID.randomUUID().toString(), title.trim()), emptyList()); title = ""; create = false }, enabled = title.isNotBlank() && !state.busy) { Text("Create playlist") }
        }
        Text(if (state.email == null) "Saved on this device. Sign in in Settings to sync." else "Your account library · ${state.email}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            label = { Text("Filter library songs, artists, or albums") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                "Smart playlists",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f).padding(top = 10.dp),
            )
            TextButton({ showDuplicates = !showDuplicates }) {
                Text(if (showDuplicates) "Hide duplicates" else "Find duplicates")
            }
        }
        androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(SmartPlaylistKind.entries.size) { index ->
                val kind = SmartPlaylistKind.entries[index]
                FilterChip(
                    selected = selectedSmart == kind,
                    onClick = { selectedSmart = if (selectedSmart == kind) null else kind },
                    label = { Text(kind.label) },
                )
            }
        }
        if (selectedSmart != null) {
            Text(
                "${selectedSmart!!.label} · ${smartResults.size} songs",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            if (smartResults.isEmpty()) {
                Text("No songs match this smart playlist yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                smartResults.take(25).forEach { meta ->
                    tracks[meta.id]?.let { track ->
                        KlyraTrackRow(track, onPlay) {
                            if (meta.playCount > 0) {
                                Text("${meta.playCount} plays", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
                            }
                        }
                    }
                }
            }
        }
        if (showDuplicates) {
            if (duplicateGroups.isEmpty()) {
                Text("No duplicate tracks detected in your Klyra library.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Text("${duplicateGroups.size} duplicate group(s) found", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.error)
                duplicateGroups.forEach { group ->
                    Text("${group.reason}: ${group.tracks.joinToString { it.title }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        playlists.forEach { playlist ->
            TextButton({ opened = if (opened == playlist.id) null else playlist.id }) { Text("${playlist.name} · ${playlist.trackIds.size} songs") }
            if (opened == playlist.id) {
                Row {
                    onDownload?.let { download ->
                        val eligible = playlist.trackIds.mapNotNull(tracks::get).filter { it.source == Source.YOUTUBE }
                        TextButton(onClick = { download(eligible.map { com.music.bitchord.data.model.Song(videoId = it.sourceId, title = it.title,
                            artist = it.artist, thumbnailUrl = it.artwork, albumName = it.album) }, playlist.id, playlist.name) }, enabled = eligible.isNotEmpty()) {
                            Icon(com.music.bitchord.ui.icons.BitChordIcons.Download, null, Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp)); Text("Download")
                        }
                    }
                    TextButton({ rename = playlist; newName = playlist.name }) { Text("Rename") }
                    TextButton({ remove = playlist }) { Text("Delete playlist") }
                }
                val unavailable = playlist.trackIds.count { tracks[it]?.source != Source.YOUTUBE }
                if (unavailable > 0) Text("$unavailable tracks need their original source and are not included in this download.", style = MaterialTheme.typography.bodySmall)
                if (playlist.trackIds.isEmpty()) Text("Add songs from Favorites below.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                playlist.trackIds.mapNotNull(tracks::get).forEach { track ->
                KlyraTrackRow(track, onPlay) {
                    val index = playlist.trackIds.indexOf(track.id)
                    TextButton({
                        val ids = playlist.trackIds.toMutableList()
                        java.util.Collections.swap(ids, index, index - 1)
                        KlyraAccount.savePlaylist(playlist.copy(trackIds = ids), tracks.values.toList())
                    }, enabled = index > 0 && !state.busy) { Text("↑") }
                    TextButton({ KlyraAccount.savePlaylist(playlist.copy(trackIds = playlist.trackIds - track.id), tracks.values.toList()) }, enabled = !state.busy) { Text("Remove") }
                }
                }
            }
        }
        Text("Favorites", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        if (filteredFavorites.isEmpty()) Text(if (searchQuery.isBlank()) "Tap the heart in Now Playing to keep a song here." else "No favorites match \"$searchQuery\".", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        filteredFavorites.forEach { track ->
            var menu by remember(track.id) { mutableStateOf(false) }
            KlyraTrackRow(track, onPlay) {
                Box {
                    TextButton({ menu = true }) { Text("Add to…") }
                    DropdownMenu(menu, { menu = false }) {
                        if (playlists.isEmpty()) DropdownMenuItem(text = { Text("Create a playlist first") }, onClick = { menu = false; create = true })
                        playlists.forEach { playlist ->
                            DropdownMenuItem(text = { Text(playlist.name) }, onClick = {
                                KlyraAccount.savePlaylist(playlist.copy(trackIds = (playlist.trackIds + track.id).distinct()), tracks.values.toList()); menu = false
                            })
                        }
                    }
                }
            }
        }
        state.message?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
    rename?.let { playlist -> AlertDialog(onDismissRequest = { rename = null }, title = { Text("Rename playlist") },
        text = { OutlinedTextField(newName, { newName = it }, singleLine = true, label = { Text("Name") }) },
        confirmButton = { TextButton({ KlyraAccount.savePlaylist(playlist.copy(name = newName.trim()), tracks.values.toList()); rename = null }, enabled = newName.isNotBlank() && !state.busy) { Text("Save") } },
        dismissButton = { TextButton({ rename = null }) { Text("Cancel") } }) }
    remove?.let { playlist -> AlertDialog(onDismissRequest = { remove = null }, title = { Text("Delete ${playlist.name}?") },
        text = { Text("This removes the playlist from your Klyra library on synced devices. Songs stay in Favorites.") },
        confirmButton = { TextButton({ KlyraAccount.deletePlaylist(playlist.id); remove = null }, enabled = !state.busy) { Text("Delete") } },
        dismissButton = { TextButton({ remove = null }) { Text("Cancel") } }) }
}

@Composable
private fun KlyraTrackRow(track: Track, onPlay: (ShelfItem) -> Unit, actions: @Composable () -> Unit) {
    val supported = track.source == Source.YOUTUBE
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
        Column(Modifier.weight(1f).clickable(enabled = supported) { onPlay(ShelfItem(track.title, track.artist, track.artwork, track.sourceId, null)) }) {
            Text(track.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(track.artist + if (!supported) " · Open in original Klyra source" else "", maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        actions()
    }
}
