package app.klyra.shared

import com.music.bitchord.data.TrackLog
import com.music.bitchord.data.innertube.StreamRace
import com.music.bitchord.data.library.LibraryTrackMeta
import com.music.bitchord.data.library.SearchFilterCriteria
import com.music.bitchord.data.library.SmartPlaylistEvaluator
import com.music.bitchord.data.library.SmartPlaylistKind
import com.music.bitchord.data.lyrics.LrcLib
import com.music.bitchord.data.scrobbling.ScrobbleQueue
import com.music.bitchord.download.DownloadRetentionPolicy
import com.music.bitchord.playback.AutoEqParser
import com.music.bitchord.playback.TenBandEq
import com.music.bitchord.playback.TenBandEqProfile
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class KlyraUpgradeTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun trackLogRedactsSecretsAndTokens() {
        val raw = "GET https://example.com?token=secret123&api_key=abc999 Authorization: Bearer eyJhbGciOiJIUzI1NiJ9.payload.sig cookie=SAPISID=xyz"
        val clean = TrackLog.redactSecrets(raw)
        assertFalse(clean.contains("secret123"))
        assertFalse(clean.contains("abc999"))
        assertFalse(clean.contains("eyJhbGciOiJIUzI1NiJ9"))
        assertTrue(clean.contains("[REDACTED]"))
    }

    @Test
    fun lrcParserRestoresBackgroundVocalsAndLongTimestamps() {
        val lrc = """
            [00:10.00]I'm falling softly
            [bg:(falling softly)]
            [102:05.50]Long DJ set line [bg:(yeah)]
        """.trimIndent()
        val parsed = LrcLib.parseLrc(lrc).filterNot { it.isGap }
        assertEquals(2, parsed.size)
        assertEquals("I'm falling softly", parsed[0].text)
        assertEquals("(falling softly)", parsed[0].background?.text)
        assertEquals(102L * 60_000L + 5_500L, parsed[1].timeMs)
        assertEquals("(yeah)", parsed[1].background?.text)
    }

    @Test
    fun streamRacePicksWinnerAndCancelsLoser() = runBlocking {
        var secondaryCancelled = false
        val winner = StreamRace.race(
            secondaryDelayMs = 50L,
            primary = {
                delay(20L)
                "primary-stream"
            },
            secondary = {
                try {
                    delay(5_000L)
                    "secondary-stream"
                } finally {
                    secondaryCancelled = true
                }
            },
        )
        assertEquals("primary-stream", winner)
        assertFalse(secondaryCancelled)
    }

    @Test
    fun streamRaceFallsBackToSecondaryWhenPrimaryReturnsNull() = runBlocking {
        val winner = StreamRace.race(
            secondaryDelayMs = 10L,
            primary = { null },
            secondary = { "fallback-stream" },
        )
        assertEquals("fallback-stream", winner)
    }

    @Test
    fun scrobbleQueuePersistsDeduplicatesAndFlushes() = runBlocking {
        ScrobbleQueue.init(tempFolder.newFolder("scrobbles"))
        ScrobbleQueue.enqueue(ScrobbleQueue.Target.LISTENBRAINZ, "Artist", "Song", "Album", 200, 1700000000L)
        ScrobbleQueue.enqueue(ScrobbleQueue.Target.LISTENBRAINZ, "Artist", "Song", "Album", 200, 1700000000L)
        assertEquals(1, ScrobbleQueue.size())
        val flushed = ScrobbleQueue.flush(ScrobbleQueue.Target.LISTENBRAINZ, nowMs = Long.MAX_VALUE) { true }
        assertEquals(1, flushed)
        assertEquals(0, ScrobbleQueue.size())
    }

    @Test
    fun autoEqParsesGraphicAndParametricProfilesAndRoundTrips() {
        val graphic = AutoEqParser.parse("GraphicEQ: 20 -2.0; 125 3.0; 1000 0.0; 16000 4.0", "HD600")
        assertNotNull(graphic)
        assertEquals(10, graphic!!.bandsDb.size)
        assertTrue(graphic.bandsDb[2] > 2.5f)
        assertTrue(graphic.preampDb <= -3.5f)

        val parametric = AutoEqParser.parse(
            "Preamp: -4.2 dB\nFilter 1: ON PK Fc 125 Hz Gain 3.5 dB Q 1.41\nFilter 2: ON HS Fc 8000 Hz Gain -2.0 dB Q 0.71",
            "SonyXM5",
        )
        assertNotNull(parametric)
        assertEquals(-4.2f, parametric!!.preampDb, 0.01f)
        assertTrue(parametric.bandsDb[2] > 2.5f)

        val roundTrip = TenBandEqProfile.deserialize(parametric.serialize())
        assertNotNull(roundTrip)
        assertEquals("SonyXM5", roundTrip!!.name)
        assertEquals(10, roundTrip.toLegacySevenBandCurve().size + 3)

        val migrated = TenBandEq.migrateFromSevenBand(listOf(6f, 4f, 1.5f, 0f, 0f, 0f, 0f))
        assertEquals(10, migrated.size)
        assertTrue(migrated[0] >= 5.5f)
    }

    @Test
    fun smartPlaylistsFiltersAndDuplicateDetectionWork() {
        val tracks = listOf(
            LibraryTrackMeta("1", "Pantropiko", "BINI", genre = "Pop", playCount = 42, monthPlayMs = 500_000, addedAtMs = 20, liked = true, lossless = true, downloaded = true, durationMs = 225_000),
            LibraryTrackMeta("2", "Pantropiko (Official Audio)", "BINI", genre = "Pop", playCount = 1, addedAtMs = 10, durationMs = 226_000),
            LibraryTrackMeta("3", "With A Smile", "Eraserheads", genre = "Rock", playCount = 0, addedAtMs = 30, downloaded = false, lossless = false, durationMs = 270_000),
        )
        assertEquals(listOf("1", "2"), SmartPlaylistEvaluator.evaluate(SmartPlaylistKind.MOST_PLAYED, tracks).map { it.id })
        assertEquals(listOf("3", "1", "2"), SmartPlaylistEvaluator.evaluate(SmartPlaylistKind.RECENTLY_ADDED, tracks).map { it.id })
        assertEquals(listOf("1"), SmartPlaylistEvaluator.evaluate(SmartPlaylistKind.TOP_50_THIS_MONTH, tracks).map { it.id })
        assertEquals(listOf("1"), SmartPlaylistEvaluator.evaluate(SmartPlaylistKind.LOSSLESS_ONLY, tracks).map { it.id })
        assertEquals(listOf("1"), SmartPlaylistEvaluator.evaluate(SmartPlaylistKind.DOWNLOADED_ONLY, tracks).map { it.id })
        assertEquals(listOf("3"), SmartPlaylistEvaluator.evaluate(SmartPlaylistKind.NEVER_PLAYED, tracks).map { it.id })
        assertEquals(listOf("1"), SmartPlaylistEvaluator.evaluate(SmartPlaylistKind.FAVORITES_BY_GENRE, tracks).map { it.id })

        val filtered = SmartPlaylistEvaluator.filter(tracks, SearchFilterCriteria(query = "bini", losslessOnly = true, downloadedOnly = true))
        assertEquals(listOf("1"), filtered.map { it.id })

        val dups = SmartPlaylistEvaluator.findDuplicates(tracks)
        assertEquals(1, dups.size)
        assertEquals(2, dups.first().tracks.size)
    }

    @Test
    fun downloadRetentionProtectsPinnedTracks() {
        assertFalse(DownloadRetentionPolicy.shouldAutoDownloadLiked(true, wifiOnly = true, isMeteredConnection = true, alreadyDownloaded = false))
        assertTrue(DownloadRetentionPolicy.shouldAutoDownloadLiked(true, wifiOnly = true, isMeteredConnection = false, alreadyDownloaded = false))

        val entries = listOf(
            DownloadRetentionPolicy.StoredEntry("pinned", 500, lastPlayedAtMs = 1, downloadedAtMs = 1, pinned = true),
            DownloadRetentionPolicy.StoredEntry("old", 400, lastPlayedAtMs = 2, downloadedAtMs = 2, pinned = false),
            DownloadRetentionPolicy.StoredEntry("recent", 400, lastPlayedAtMs = 10, downloadedAtMs = 10, pinned = false),
        )
        val evict = DownloadRetentionPolicy.selectEvictions(entries, storageCapBytes = 900)
        assertEquals(listOf("old"), evict.map { it.id })
    }

    @Test
    fun replayStatsSyncMergesAndroidAndWindowsAdditively() {
        val android = ReplayStatsSync.MonthStatsRecord("2026-12", "android-1", 1000, mapOf("a" to 600, "b" to 400), mapOf("BINI" to 1000), mapOf("2026-12-01" to 1000), 10)
        val windows = ReplayStatsSync.MonthStatsRecord("2026-12", "win-1", 500, mapOf("a" to 500), mapOf("BINI" to 500), mapOf("2026-12-01" to 500), 20)
        val merged = ReplayStatsSync.mergeByMonth(listOf(android, windows))["2026-12"]!!
        assertEquals(1500L, merged.totalMs)
        assertEquals(1100L, merged.trackMs["a"])
        assertEquals(400L, merged.trackMs["b"])
        assertEquals(1500L, merged.artistMs["BINI"])
        assertEquals(20L, merged.updatedAtMs)
    }
}
