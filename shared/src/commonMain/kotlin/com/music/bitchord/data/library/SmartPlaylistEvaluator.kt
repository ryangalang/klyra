package com.music.bitchord.data.library

import kotlin.math.abs

enum class SmartPlaylistKind(val label: String, val description: String) {
    MOST_PLAYED("Most Played", "Your highest-play-count tracks across your library."),
    RECENTLY_ADDED("Recently Added", "Newest tracks added or downloaded to Klyra."),
    TOP_50_THIS_MONTH("Top 50 This Month", "Most listened songs this calendar month."),
    LOSSLESS_ONLY("Lossless Only", "FLAC, ALAC, WAV, and DSD recordings."),
    DOWNLOADED_ONLY("Downloaded Only", "Available offline without a network connection."),
    NEVER_PLAYED("Never Played", "Saved songs waiting for their first listen."),
    FAVORITES_BY_GENRE("Favorites by Genre", "Liked tracks grouped around your top genre."),
}

/** Lightweight track projection usable across Android, Windows, and unit tests. */
data class LibraryTrackMeta(
    val id: String,
    val title: String,
    val artist: String,
    val album: String = "",
    val genre: String = "",
    val isrc: String? = null,
    val durationMs: Long = 0L,
    val addedAtMs: Long = 0L,
    val playCount: Int = 0,
    val monthPlayMs: Long = 0L,
    val liked: Boolean = false,
    val downloaded: Boolean = false,
    val lossless: Boolean = false,
    val source: String = "youtube",
)

data class SearchFilterCriteria(
    val query: String = "",
    val losslessOnly: Boolean = false,
    val downloadedOnly: Boolean = false,
    val minDurationMs: Long = 0L,
    val maxDurationMs: Long = Long.MAX_VALUE,
    val sourceFilter: String? = null,
)

data class PlaylistFolder(
    val id: String,
    val name: String,
    val playlistIds: List<String> = emptyList(),
)

data class DuplicateGroup(
    val reason: String,
    val tracks: List<LibraryTrackMeta>,
)

object SmartPlaylistEvaluator {

    fun evaluate(
        kind: SmartPlaylistKind,
        tracks: List<LibraryTrackMeta>,
        preferredGenre: String? = null,
        limit: Int = 50,
    ): List<LibraryTrackMeta> = when (kind) {
        SmartPlaylistKind.MOST_PLAYED ->
            tracks.filter { it.playCount > 0 }.sortedByDescending { it.playCount }.take(limit)

        SmartPlaylistKind.RECENTLY_ADDED ->
            tracks.filter { it.addedAtMs > 0L }.sortedByDescending { it.addedAtMs }.take(limit)

        SmartPlaylistKind.TOP_50_THIS_MONTH ->
            tracks.filter { it.monthPlayMs > 0L }.sortedByDescending { it.monthPlayMs }.take(50)

        SmartPlaylistKind.LOSSLESS_ONLY ->
            tracks.filter { it.lossless }.sortedBy { it.title.lowercase() }

        SmartPlaylistKind.DOWNLOADED_ONLY ->
            tracks.filter { it.downloaded }.sortedByDescending { it.addedAtMs }

        SmartPlaylistKind.NEVER_PLAYED ->
            tracks.filter { it.playCount == 0 }.sortedByDescending { it.addedAtMs }

        SmartPlaylistKind.FAVORITES_BY_GENRE -> {
            val liked = tracks.filter { it.liked }
            val targetGenre = preferredGenre?.takeIf { it.isNotBlank() }
                ?: liked.map { it.genre }.filter { it.isNotBlank() }.groupingBy { it.lowercase() }.eachCount()
                    .maxByOrNull { it.value }?.key
            if (targetGenre == null) liked else liked.filter { it.genre.equals(targetGenre, ignoreCase = true) }
        }
    }

    fun filter(tracks: List<LibraryTrackMeta>, criteria: SearchFilterCriteria): List<LibraryTrackMeta> {
        val q = criteria.query.trim().lowercase()
        return tracks.filter { t ->
            val matchesQuery = q.isEmpty() ||
                t.title.lowercase().contains(q) ||
                t.artist.lowercase().contains(q) ||
                t.album.lowercase().contains(q)
            val matchesLossless = !criteria.losslessOnly || t.lossless
            val matchesDownloaded = !criteria.downloadedOnly || t.downloaded
            val matchesDuration = t.durationMs <= 0L || (t.durationMs in criteria.minDurationMs..criteria.maxDurationMs)
            val matchesSource = criteria.sourceFilter.isNullOrBlank() || t.source.equals(criteria.sourceFilter, ignoreCase = true)
            matchesQuery && matchesLossless && matchesDownloaded && matchesDuration && matchesSource
        }
    }

    /**
     * Detects duplicate tracks by exact ID, ISRC, or normalized title+artist
     * within a ±4 second duration tolerance.
     */
    fun findDuplicates(tracks: List<LibraryTrackMeta>, durationToleranceMs: Long = 4_000L): List<DuplicateGroup> {
        val result = mutableListOf<DuplicateGroup>()
        val used = mutableSetOf<String>()

        // 1. Exact ISRC duplicates
        tracks.filter { !it.isrc.isNullOrBlank() }
            .groupBy { it.isrc!!.trim().uppercase() }
            .filter { it.value.size > 1 }
            .forEach { (isrc, group) ->
                result += DuplicateGroup("Same ISRC ($isrc)", group)
                group.forEach { used += it.id }
            }

        // 2. Normalized title + artist + near duration
        val remaining = tracks.filter { it.id !in used }
        remaining.groupBy { normalize(it.title) to normalize(it.artist) }
            .filter { (key, list) -> key.first.isNotEmpty() && list.size > 1 }
            .forEach { (_, list) ->
                val cluster = mutableListOf<LibraryTrackMeta>()
                val baseDuration = list.first().durationMs
                for (item in list) {
                    if (baseDuration <= 0L || item.durationMs <= 0L || abs(item.durationMs - baseDuration) <= durationToleranceMs) {
                        cluster += item
                    }
                }
                if (cluster.size > 1) {
                    result += DuplicateGroup("Same title & artist", cluster)
                }
            }
        return result
    }

    private fun normalize(value: String): String =
        value.lowercase()
            .replace(Regex("""\([^)]*\)|\[[^\]]*]"""), "")
            .replace(Regex("""[^a-z0-9]+"""), " ")
            .trim()
}
