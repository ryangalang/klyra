package com.music.bitchord.ui.player

import com.music.bitchord.data.lyrics.LyricLine

/**
 * Index of the last line whose timestamp is at or before [positionMs], or -1.
 *
 * Lines are sorted by [LyricLine.timeMs] by every parser, so this answers the
 * same question as `indexOfLast { it.timeMs <= positionMs }` in O(log n)
 * instead of walking the whole list. That matters because the lyric clock ticks
 * every frame and this is asked from a `derivedStateOf` on each tick.
 */
internal fun lastLineAtOrBefore(lines: List<LyricLine>, positionMs: Long): Int {
    var low = 0
    var high = lines.lastIndex
    var found = -1
    while (low <= high) {
        val mid = (low + high) ushr 1
        if (lines[mid].timeMs <= positionMs) {
            found = mid
            low = mid + 1
        } else {
            high = mid - 1
        }
    }
    return found
}

/** Keep every unfinished vocal visible, including overlaps spanning more than two rows. */
internal fun activeLyricRows(lines: List<LyricLine>, positionMs: Long): List<Int> {
    val latest = lastLineAtOrBefore(lines, positionMs)
    if (latest < 0) return emptyList()
    var rows: ArrayList<Int>? = null
    for (index in 0..latest) {
        val line = lines[index]
        val keep = index == latest || (!line.isGap &&
            (line.hasKnownEnd || line.background?.hasKnownEnd == true) &&
            positionMs < line.endMs)
        if (keep) {
            if (rows == null) rows = ArrayList(4)
            rows.add(index)
        }
    }
    return rows ?: emptyList()
}
