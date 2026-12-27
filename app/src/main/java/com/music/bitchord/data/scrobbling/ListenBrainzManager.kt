package com.music.bitchord.data.scrobbling

import com.music.bitchord.data.DebugLog as Log
import com.music.bitchord.data.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import com.music.bitchord.data.Http
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

object ListenBrainzManager {
    private const val TAG = "ListenBrainzManager"
    private const val API_URL = "https://api.listenbrainz.org/1/submit-listens"

    suspend fun submitPlayingNow(
        token: String,
        song: Song?,
        positionMs: Long,
        durationMsOverride: Long? = null,
        primaryArtistOnly: Boolean = false,
    ): Boolean {
        if (token.isBlank() || song == null) return false
        return withContext(Dispatchers.IO) {
            try {
                val durationMs = durationMsOverride ?: parseDurationMs(song.durationText)
                val releaseName = song.albumName.orEmpty()
                val artist = if (primaryArtistOnly) song.artist.primaryArtist() else song.artist
                val bodyJson = buildJsonObject {
                    put("listen_type", "playing_now")
                    putJsonArray("payload") {
                        add(buildJsonObject {
                            putJsonObject("track_metadata") {
                                put("artist_name", artist)
                                put("track_name", song.title)
                                if (releaseName.isNotBlank()) put("release_name", releaseName)
                                putJsonObject("additional_info") {
                                    if (durationMs > 0) put("duration_ms", durationMs)
                                    put("position_ms", positionMs)
                                    put("submission_client", "Klyra")
                                }
                            }
                        })
                    }
                }.toString()
                Log.d(TAG, "submitPlayingNow: $bodyJson")
                val body = bodyJson.toRequestBody("application/json".toMediaType())
                val request =
                    Request.Builder()
                        .url(API_URL)
                        .post(body)
                        .addHeader("Content-Type", "application/json")
                        .addHeader("Authorization", "Token $token")
                        .build()

                Http.client.newCall(request).execute().use { resp ->
                    if (resp.isSuccessful) {
                        Log.d(TAG, "playing_now submitted for ${song.title}")
                        true
                    } else {
                        val bodyText = try { resp.body?.string() ?: "" } catch (_: Exception) { "" }
                        Log.w(TAG, "playing_now submit failed: ${resp.code} - $bodyText")
                        false
                    }
                }
            } catch (ex: Exception) {
                Log.e(TAG, "submitPlayingNow failed", ex)
                false
            }
        }
    }

    suspend fun submitFinished(
        token: String,
        song: Song?,
        startMs: Long,
        endMs: Long,
        durationMsOverride: Long? = null,
        primaryArtistOnly: Boolean = false,
    ): Boolean {
        if (token.isBlank() || song == null) return false
        val submitted = withContext(Dispatchers.IO) {
            val durationMs = durationMsOverride ?: parseDurationMs(song.durationText)
            val releaseName = song.albumName.orEmpty()
            var listenedAtStart = startMs / 1000L
            val minListenTs = 1033430400L
            if (listenedAtStart < minListenTs) {
                listenedAtStart = System.currentTimeMillis() / 1000L
            }
            val artist = if (primaryArtistOnly) song.artist.primaryArtist() else song.artist
            try {
                val bodyJson = buildJsonObject {
                    put("listen_type", "single")
                    putJsonArray("payload") {
                        add(buildJsonObject {
                            put("listened_at", listenedAtStart)
                            putJsonObject("track_metadata") {
                                put("artist_name", artist)
                                put("track_name", song.title)
                                if (releaseName.isNotBlank()) put("release_name", releaseName)
                                putJsonObject("additional_info") {
                                    if (durationMs > 0) put("duration_ms", durationMs)
                                    put("start_ms", startMs)
                                    put("end_ms", endMs)
                                    put("submission_client", "Klyra")
                                }
                            }
                        })
                    }
                }.toString()
                Log.d(TAG, "submitFinished: $bodyJson")
                val body = bodyJson.toRequestBody("application/json".toMediaType())
                val request =
                    Request.Builder()
                        .url(API_URL)
                        .post(body)
                        .addHeader("Content-Type", "application/json")
                        .addHeader("Authorization", "Token $token")
                        .build()

                Http.client.newCall(request).execute().use { resp ->
                    if (resp.isSuccessful) {
                        Log.d(TAG, "finished listen submitted for ${song.title}")
                        true
                    } else {
                        val bodyText = try { resp.body?.string() ?: "" } catch (_: Exception) { "" }
                        Log.w(TAG, "finished listen submit failed: ${resp.code} - $bodyText")
                        false
                    }
                }
            } catch (ex: Exception) {
                Log.e(TAG, "submitFinished failed", ex)
                false
            }
        }
        val durationMs = durationMsOverride ?: parseDurationMs(song.durationText)
        val artist = if (primaryArtistOnly) song.artist.primaryArtist() else song.artist
        if (submitted) {
            flushPending(token)
        } else {
            val ts = (startMs / 1000L).let { if (it < 1033430400L) System.currentTimeMillis() / 1000L else it }
            ScrobbleQueue.enqueue(
                target = ScrobbleQueue.Target.LISTENBRAINZ,
                artist = artist,
                track = song.title,
                album = song.albumName,
                durationSeconds = (durationMs / 1000L).toInt(),
                timestampSeconds = ts,
            )
        }
        return submitted
    }

    suspend fun flushPending(token: String): Int {
        if (token.isBlank()) return 0
        return ScrobbleQueue.flush(ScrobbleQueue.Target.LISTENBRAINZ) { pending ->
            submitSingleRaw(
                token = token,
                artist = pending.artist,
                title = pending.track,
                album = pending.album,
                durationMs = pending.durationSeconds * 1000L,
                listenedAtSeconds = pending.timestampSeconds,
            )
        }
    }

    private suspend fun submitSingleRaw(
        token: String,
        artist: String,
        title: String,
        album: String?,
        durationMs: Long,
        listenedAtSeconds: Long,
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            val bodyJson = buildJsonObject {
                put("listen_type", "single")
                putJsonArray("payload") {
                    add(buildJsonObject {
                        put("listened_at", listenedAtSeconds)
                        putJsonObject("track_metadata") {
                            put("artist_name", artist)
                            put("track_name", title)
                            if (!album.isNullOrBlank()) put("release_name", album)
                            putJsonObject("additional_info") {
                                if (durationMs > 0) put("duration_ms", durationMs)
                                put("submission_client", "Klyra")
                            }
                        }
                    })
                }
            }.toString()
            val request = Request.Builder()
                .url(API_URL)
                .post(bodyJson.toRequestBody("application/json".toMediaType()))
                .addHeader("Content-Type", "application/json")
                .addHeader("Authorization", "Token $token")
                .build()
            Http.client.newCall(request).execute().use { it.isSuccessful }
        } catch (_: Exception) {
            false
        }
    }

    private fun parseDurationMs(text: String?): Long {
        if (text == null) return 0L
        val parts = text.split(":")
        if (parts.size != 2) return 0L
        val minutes = parts[0].toLongOrNull() ?: return 0L
        val seconds = parts[1].toLongOrNull() ?: return 0L
        return (minutes * 60 + seconds) * 1000
    }

    private fun escapeJson(s: String): String = s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n")
}
