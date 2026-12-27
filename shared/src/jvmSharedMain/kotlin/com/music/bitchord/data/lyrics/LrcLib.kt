package com.music.bitchord.data.lyrics

import com.music.bitchord.data.Http
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Request
import kotlin.math.abs

/**
 * Lyrics from LRCLIB — a free, key-less, community lyrics database.
 *
 * Two calls: an exact `get` keyed on artist + title + duration, and a fuzzy
 * `search` when that misses (YouTube Music titles carry "(From ...)" and
 * "| Official Video" noise that the exact endpoint won't match). Results are
 * line-synced `[mm:ss.xx]` LRC — LRCLIB has no word-level timing, so
 * highlighting is per line.
 */
object LrcLib {

    private const val BASE = "https://lrclib.net/api"
    private const val AGENT = "Klyra (https://github.com/kushagrasinghx/BitChord)"

    private val json = Json { ignoreUnknownKeys = true }

    /** A selectable result returned by LRCLIB manual search. */
    data class SearchCandidate(
        val trackName: String,
        val artistName: String,
        val albumName: String?,
        val durationSeconds: Int,
        val syncedLyrics: String?,
        val plainLyrics: String?,
        val instrumental: Boolean,
    ) {
        val hasSynced: Boolean get() = !syncedLyrics.isNullOrBlank()
    }

    /** Runs a manual search against LRCLIB and returns ranked candidates for user selection. */
    suspend fun searchCandidates(title: String, artist: String = ""): List<SearchCandidate> =
        withContext(Dispatchers.IO) {
            val url = "$BASE/search".toHttpUrl().newBuilder()
                .apply {
                    if (title.isNotBlank()) addQueryParameter("track_name", title.trim())
                    if (artist.isNotBlank()) addQueryParameter("artist_name", artist.trim())
                }
                .build()
            val body = runCatching { get(url.toString()) }.getOrNull() ?: return@withContext emptyList()
            val hits = runCatching { json.parseToJsonElement(body) as? JsonArray }.getOrNull() ?: return@withContext emptyList()
            hits.mapNotNull { it as? JsonObject }.mapNotNull { obj ->
                val name = obj["trackName"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                val art = obj["artistName"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                if (name.isEmpty() && art.isEmpty()) return@mapNotNull null
                val synced = obj["syncedLyrics"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                val plain = obj["plainLyrics"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                val instrumental = obj["instrumental"]?.jsonPrimitive?.contentOrNull?.toBooleanStrictOrNull() ?: false
                if (synced == null && plain == null && !instrumental) return@mapNotNull null
                SearchCandidate(
                    trackName = name,
                    artistName = art,
                    albumName = obj["albumName"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() },
                    durationSeconds = (obj["duration"]?.jsonPrimitive?.doubleOrNull ?: 0.0).toInt(),
                    syncedLyrics = synced,
                    plainLyrics = plain,
                    instrumental = instrumental,
                )
            }
        }

    /** Parses either synced LRC or plain unsynced text into [LyricLine]s. */
    fun parsePlainOrSynced(synced: String?, plain: String?): List<LyricLine> {
        if (!synced.isNullOrBlank()) {
            val parsed = parseLrc(synced)
            if (parsed.isNotEmpty()) return parsed
        }
        return plain?.lineSequence()?.mapNotNull { raw ->
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) null else LyricLine(timeMs = 0L, text = trimmed)
        }?.toList().orEmpty()
    }

    /** Synced lyrics for a track, or null when nothing usable is published. */
    suspend fun lyrics(title: String, artist: String, durationMs: Long): List<LyricLine>? =
        withContext(Dispatchers.IO) {
            val cleanTitle = title.clean()
            val cleanArtist = artist.clean()
            val seconds = (durationMs / 1000).toInt()

            val exact = runCatching { exactMatch(cleanTitle, cleanArtist, seconds) }.getOrNull()
            val synced = exact ?: runCatching { bestSearchHit(cleanTitle, cleanArtist, seconds) }
                .getOrNull()
            synced?.let(::parseLrc)?.takeIf { it.isNotEmpty() }
        }

    private fun exactMatch(title: String, artist: String, seconds: Int): String? {
        val url = "$BASE/get".toHttpUrl().newBuilder()
            .addQueryParameter("track_name", title)
            .addQueryParameter("artist_name", artist)
            .addQueryParameter("duration", seconds.toString())
            .build()
        val body = get(url.toString()) ?: return null
        return (json.parseToJsonElement(body) as? JsonObject)
            ?.get("syncedLyrics")?.jsonPrimitive?.contentOrNull
    }

    /**
     * Fuzzy fallback. Prefers whichever hit is closest in length to what we're
     * actually playing — same song, different edit, would drift otherwise.
     */
    private fun bestSearchHit(title: String, artist: String, seconds: Int): String? {
        val url = "$BASE/search".toHttpUrl().newBuilder()
            .addQueryParameter("track_name", title)
            .addQueryParameter("artist_name", artist)
            .build()
        val body = get(url.toString()) ?: return null
        val hits = json.parseToJsonElement(body) as? JsonArray ?: return null
        return hits.mapNotNull { it as? JsonObject }
            .filter { it["syncedLyrics"]?.jsonPrimitive?.contentOrNull?.isNotBlank() == true }
            .minByOrNull {
                val d = it["duration"]?.jsonPrimitive?.doubleOrNull ?: 0.0
                abs(d - seconds)
            }
            ?.get("syncedLyrics")?.jsonPrimitive?.contentOrNull
    }

    private fun get(url: String): String? {
        val request = Request.Builder().url(url).header("User-Agent", AGENT).build()
        Http.client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            return response.body?.string()
        }
    }

    /**
     * `[mm:ss.xx] words`. Metadata tags carry no timestamp and fall out on
     * their own. A stamp with no words marks an instrumental break; those are
     * kept, but only where the silence is long enough to be worth showing —
     * otherwise the line would blink out between two sung phrases. A stamp
     * with nothing after it closes the final line, so it always survives.
     */
    fun parseLrc(lrc: String): List<LyricLine> {
        val rawParsed = mutableListOf<LyricLine>()
        for (line in lrc.lineSequence()) {
            val trimmed = line.trim()
            // Standalone `[bg:...]` background-vocal continuation line attaches to the previous lead line.
            val bgMatch = BG_LINE.matchEntire(trimmed)
            if (bgMatch != null && rawParsed.isNotEmpty()) {
                val bgBody = bgMatch.groupValues[1].trim()
                val bgStamp = STAMP.find(bgBody)
                val bgTimeMs = bgStamp?.let(::msOf) ?: rawParsed.last().timeMs
                val bgTextClean = bgBody.replace(STAMP, "").trim()
                val (bgNoAlign, bgAlign) = stripAlignmentMarker(bgTextClean)
                val bgText = bgNoAlign.replace(WORD_STAMP, "").trim()
                if (bgText.isNotEmpty()) {
                    val prev = rawParsed.last()
                    rawParsed[rawParsed.lastIndex] = prev.copy(
                        background = LyricLine(
                            timeMs = bgTimeMs,
                            text = bgText,
                            words = parseWordRuns(bgNoAlign),
                            alignment = bgAlign,
                        ),
                    )
                }
                continue
            }
            val match = STAMP.find(trimmed) ?: continue
            val (minutes, seconds, fraction) = match.destructured
            // Two digits mean centiseconds, three mean milliseconds.
            val fractionMs = when (fraction.length) {
                2 -> fraction.toLong() * 10
                3 -> fraction.toLong()
                else -> 0L
            }
            val body = trimmed.substring(match.range.last + 1)
            // Detect the RTL marker that was written by [toEnhancedLrc].
            val (text, alignment) = stripAlignmentMarker(body)
            val lineMs = minutes.toLong() * 60_000 + seconds.toLong() * 1_000 + fractionMs
            // Also support inline `[bg:...]` marker at the end of a timestamped line.
            val inlineBg = INLINE_BG.find(text)
            val leadSource = if (inlineBg != null) text.substring(0, inlineBg.range.first).trimEnd() else text
            val inlineBgObj = inlineBg?.groupValues?.get(1)?.trim()?.takeIf { it.isNotEmpty() }?.let { rawBg ->
                LyricLine(
                    timeMs = lineMs,
                    text = rawBg.replace(WORD_STAMP, "").trim(),
                    words = parseWordRuns(rawBg),
                    alignment = alignment,
                )
            }
            rawParsed += LyricLine(
                timeMs = lineMs,
                // Stripped rather than rebuilt from the runs below: the spacing
                // and punctuation between two words belong to the line, and
                // re-joining the words with single spaces would quietly rewrite
                // a line that never had them.
                text = leadSource.replace(WORD_STAMP, "").trim(),
                words = parseWordRuns(leadSource),
                background = inlineBgObj,
                alignment = alignment,
            )
        }
        val all = rawParsed.sortedBy { it.timeMs }

        val kept = all.filterIndexed { index, line ->
            if (!line.isGap) return@filterIndexed true
            // A trailing stamp closes off the last line — that's the outro.
            val next = all.getOrNull(index + 1) ?: return@filterIndexed true
            next.timeMs - line.timeMs >= MIN_GAP_MS
        }

        // Nothing stands for the intro — LRC files start at the first sung
        // word — so give the run-up its own break when it's long enough.
        val first = kept.firstOrNull() ?: return kept
        return if (!first.isGap && first.timeMs >= MIN_GAP_MS) {
            listOf(LyricLine(0L, "")) + kept
        } else {
            kept
        }
    }

    /**
     * Strip the alignment marker written by [toEnhancedLrc] and return the
     * clean body along with the recovered alignment.
     *
     * The marker is `<R>` — a word-stamp-looking token that never appears in
     * genuine A2 output (word stamps use `<mm:ss.xx>`, not bare `<R>`). It sits
     * at the very start of the body, before the first real stamp.
     */
    private fun stripAlignmentMarker(body: String): Pair<String, LyricAlignment> {
        if (body.startsWith(ALIGNMENT_MARKER)) {
            return body.substringAfter(ALIGNMENT_MARKER) to LyricAlignment.End
        }
        return body to LyricAlignment.Start
    }

    private const val ALIGNMENT_MARKER = "<R>"

    /**
     * YouTube Music titles are noisy — "(From "Raees")", "| Official Video",
     * "(Lyrical)" — and LRCLIB matches on the plain song name.
     */
    private fun String.clean(): String = this
        .replace(NOISE, " ")
        .substringBefore(" | ")
        .replace(Regex("\\s+"), " ")
        .trim()
        .ifBlank { this }

    /**
     * The `<mm:ss.xx>` runs of an "enhanced" A2 line, as words.
     *
     * Each run ends where the next one starts, which is why a line written by
     * [toEnhancedLrc] closes with a bare stamp: that last one names no word, it
     * just states where the previous one stopped. A run with no text is
     * therefore a terminator rather than a word, here and in the files other
     * A2 writers produce.
     *
     * Empty for a plain line, which is what keeps [LyricLine.isWordSynced]
     * honest — a line-synced source stays line-synced through this.
     */
    private fun parseWordRuns(body: String): List<LyricWord> {
        val marks = WORD_STAMP.findAll(body).toList()
        if (marks.isEmpty()) return emptyList()
        val runs = marks.mapIndexed { index, mark ->
            val until = marks.getOrNull(index + 1)?.range?.first ?: body.length
            msOf(mark) to body.substring(mark.range.last + 1, until)
        }
        // The next run's stamp is this one's end — including when that run is
        // the closing terminator, which is the only thing that gives the last
        // word of a line an end at all. A run with no space after it is one
        // syllable of a word that carries on, which is how [toEnhancedLrc]
        // writes a word whose syllables were timed apart.
        return wordsFromRuns(
            runs.mapIndexed { index, (startMs, text) ->
                TimedRun(startMs, runs.getOrNull(index + 1)?.first ?: startMs, text)
            },
        )
    }

    private fun msOf(mark: MatchResult): Long {
        val (minutes, seconds, fraction) = mark.destructured
        val fractionMs = when (fraction.length) {
            2 -> fraction.toLong() * 10
            3 -> fraction.toLong()
            else -> 0L
        }
        return minutes.toLong() * 60_000 + seconds.toLong() * 1_000 + fractionMs
    }

    private val STAMP = Regex("""\[(\d{1,3}):(\d{2})[.:](\d{2,3})]""")
    private val WORD_STAMP = Regex("""<(\d{1,3}):(\d{2})[.:](\d{2,3})>""")
    private val BG_LINE = Regex("""^\[bg:(.*)]$""", RegexOption.IGNORE_CASE)
    private val INLINE_BG = Regex("""\[bg:([^\]]*)]""", RegexOption.IGNORE_CASE)
    private val NOISE = Regex(
        """\((?:from|feat\.?|official|lyrical|video|audio)[^)]*\)|\[(?!bg:)[^]]*]|""" +
            """\b(?:official (?:video|audio|music video)|lyrical|full song|4k video)\b""",
        RegexOption.IGNORE_CASE,
    )
}
