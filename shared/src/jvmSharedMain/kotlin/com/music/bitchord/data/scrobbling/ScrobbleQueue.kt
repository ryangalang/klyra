package com.music.bitchord.data.scrobbling

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/**
 * Bounded, atomic offline retry queue for failed Last.fm and ListenBrainz scrobbles.
 * Prevents permanently losing listening history when commuting or offline.
 */
object ScrobbleQueue {
    enum class Target { LASTFM, LISTENBRAINZ }

    @Serializable
    data class PendingScrobble(
        val id: String,
        val target: Target,
        val artist: String,
        val track: String,
        val album: String? = null,
        val durationSeconds: Int = 0,
        val timestampSeconds: Long,
        val attempts: Int = 0,
        val nextRetryAtMs: Long = 0L,
    )

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val mutex = Mutex()
    private var file: File? = null
    private val entries = ArrayDeque<PendingScrobble>()

    private const val MAX_ENTRIES = 500
    private const val MAX_ATTEMPTS = 8
    private const val BASE_BACKOFF_MS = 30_000L
    private const val MAX_BACKOFF_MS = 6L * 60L * 60L * 1000L

    fun init(directory: File) {
        file = File(directory, "scrobble_retry_queue.json")
        loadFromDisk()
    }

    private fun loadFromDisk() {
        val target = file ?: return
        if (!target.exists()) return
        runCatching {
            val decoded = json.decodeFromString<List<PendingScrobble>>(target.readText())
            entries.clear()
            decoded.takeLast(MAX_ENTRIES).forEach { entries.addLast(it) }
        }
    }

    private fun saveToDisk() {
        val target = file ?: return
        runCatching {
            target.parentFile?.mkdirs()
            val temp = File(target.parentFile, "${target.name}.tmp")
            temp.writeText(json.encodeToString(entries.toList()))
            try {
                Files.move(temp.toPath(), target.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
            } catch (_: Exception) {
                Files.move(temp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
            }
        }
    }

    suspend fun enqueue(
        target: Target,
        artist: String,
        track: String,
        album: String?,
        durationSeconds: Int,
        timestampSeconds: Long,
    ) = mutex.withLock {
        val key = "${target.name}:$artist:$track:$timestampSeconds"
        if (entries.any { it.id == key }) return@withLock
        while (entries.size >= MAX_ENTRIES) {
            entries.removeFirst()
        }
        entries.addLast(
            PendingScrobble(
                id = key,
                target = target,
                artist = artist,
                track = track,
                album = album,
                durationSeconds = durationSeconds,
                timestampSeconds = timestampSeconds,
                attempts = 1,
                nextRetryAtMs = System.currentTimeMillis() + BASE_BACKOFF_MS,
            ),
        )
        saveToDisk()
    }

    suspend fun size(): Int = mutex.withLock { entries.size }

    /**
     * Attempts to deliver due items for [target] using [submit]. Items that succeed
     * are removed; failed items back off exponentially and are dropped after [MAX_ATTEMPTS].
     */
    suspend fun flush(
        target: Target,
        nowMs: Long = System.currentTimeMillis(),
        submit: suspend (PendingScrobble) -> Boolean,
    ): Int = mutex.withLock {
        val due = entries.filter { it.target == target && it.nextRetryAtMs <= nowMs }
        if (due.isEmpty()) return@withLock 0
        var delivered = 0
        val updated = ArrayList<PendingScrobble>(entries.size)
        for (item in entries) {
            if (item.target != target || item.nextRetryAtMs > nowMs) {
                updated += item
                continue
            }
            val ok = runCatching { submit(item) }.getOrDefault(false)
            if (ok) {
                delivered++
            } else if (item.attempts < MAX_ATTEMPTS) {
                val shift = item.attempts.coerceIn(0, 10)
                val delayMs = (BASE_BACKOFF_MS shl shift).coerceAtMost(MAX_BACKOFF_MS)
                updated += item.copy(attempts = item.attempts + 1, nextRetryAtMs = nowMs + delayMs)
            }
        }
        entries.clear()
        updated.forEach { entries.addLast(it) }
        saveToDisk()
        delivered
    }
}
