package com.music.bitchord.download

/**
 * Pure policy helpers for "Keep Liked Songs Downloaded", Wi-Fi-only auto-downloads,
 * pinned download protection, and smart LRU storage cap cleanup.
 */
object DownloadRetentionPolicy {

    data class StoredEntry(
        val id: String,
        val sizeBytes: Long,
        val lastPlayedAtMs: Long,
        val downloadedAtMs: Long,
        val pinned: Boolean,
    )

    /** Returns true when an automatic liked-song download is allowed to run right now. */
    fun shouldAutoDownloadLiked(
        keepLikedDownloaded: Boolean,
        wifiOnly: Boolean,
        isMeteredConnection: Boolean?,
        alreadyDownloaded: Boolean,
    ): Boolean {
        if (!keepLikedDownloaded || alreadyDownloaded) return false
        if (wifiOnly && isMeteredConnection == true) return false
        return true
    }

    /**
     * Selects unpinned downloads to evict (least recently played first, falling back to
     * oldest downloaded) until total retained size fits under [storageCapBytes].
     * Pinned downloads are strictly protected from automatic eviction.
     */
    fun selectEvictions(entries: List<StoredEntry>, storageCapBytes: Long): List<StoredEntry> {
        if (storageCapBytes <= 0L) return emptyList()
        var total = entries.sumOf { it.sizeBytes.coerceAtLeast(0L) }
        if (total <= storageCapBytes) return emptyList()

        val candidates = entries
            .filterNot { it.pinned }
            .sortedWith(compareBy<StoredEntry> { it.lastPlayedAtMs }.thenBy { it.downloadedAtMs })

        val evict = mutableListOf<StoredEntry>()
        for (item in candidates) {
            if (total <= storageCapBytes) break
            evict += item
            total -= item.sizeBytes.coerceAtLeast(0L)
        }
        return evict
    }
}
