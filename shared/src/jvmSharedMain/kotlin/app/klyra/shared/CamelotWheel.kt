package app.klyra.shared

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs

/**
 * Transition presets for AutoMix 2.0.
 */
enum class AutoMixStyle(val label: String, val description: String) {
    SMART_DJ("Smart DJ", "Automatically matches beat, key, and energy per song pair."),
    SMOOTH("Smooth", "Gentle, vocal-safe fades suited for chill & ballad tracks."),
    CLUB_DJ("Club / DJ", "Longer beatmatched blends with bass swap & filter sweeps."),
    QUICK_CUT("Quick Cut", "Tight ~1.5s handoff that preserves live or spoken endings."),
    ECHO_OUT("Echo Out", "Fades the outgoing beat into a dark echo tail before the drop."),
}

/**
 * Live state exposed while an AutoMix transition is actively blending two songs.
 */
data class AutoMixLiveState(
    val active: Boolean = false,
    val fromBpm: Int? = null,
    val toBpm: Int? = null,
    val technique: String? = null,
    val harmonicMatch: Boolean = false,
) {
    fun pillLabel(): String? {
        if (!active) return null
        val bpm = if (fromBpm != null && toBpm != null) "$fromBpm → $toBpm BPM" else null
        val parts = listOfNotNull("Mixing", bpm, technique)
        return parts.joinToString(" · ")
    }
}

object AutoMixLiveBus {
    private val _state = MutableStateFlow(AutoMixLiveState())
    val state: StateFlow<AutoMixLiveState> = _state.asStateFlow()

    private val _preferredStyle = MutableStateFlow(AutoMixStyle.SMART_DJ)
    val preferredStyle: StateFlow<AutoMixStyle> = _preferredStyle.asStateFlow()

    fun setPreferredStyle(style: AutoMixStyle) {
        _preferredStyle.value = style
    }

    fun update(next: AutoMixLiveState) {
        _state.value = next
    }

    fun clear() {
        _state.value = AutoMixLiveState()
    }
}

/**
 * Camelot Wheel harmonic compatibility helper for ordering Autoplay & Queue transitions.
 */
object CamelotWheel {
    private val KEY_TO_CAMELOT = mapOf(
        "abm" to "1A", "g#m" to "1A", "b" to "1B", "cb" to "1B",
        "ebm" to "2A", "d#m" to "2A", "f#" to "2B", "gb" to "2B",
        "bbm" to "3A", "a#m" to "3A", "db" to "3B", "c#" to "3B",
        "fm" to "4A", "ab" to "4B", "g#" to "4B",
        "cm" to "5A", "eb" to "5B", "d#" to "5B",
        "gm" to "6A", "bb" to "6B", "a#" to "6B",
        "dm" to "7A", "f" to "7B",
        "am" to "8A", "c" to "8B",
        "em" to "9A", "g" to "9B",
        "bm" to "10A", "d" to "10B",
        "f#m" to "11A", "gbm" to "11A", "a" to "11B",
        "dbm" to "12A", "c#m" to "12A", "e" to "12B",
    )

    fun toCamelot(musicalKey: String?): String? {
        if (musicalKey.isNullOrBlank()) return null
        val cleaned = musicalKey.trim().lowercase()
            .replace("major", "")
            .replace("maj", "")
            .replace("minor", "m")
            .replace("min", "m")
            .replace(" ", "")
        return KEY_TO_CAMELOT[cleaned]
            ?: cleaned.uppercase().takeIf { it.matches(Regex("(?:[1-9]|1[0-2])[AB]")) }
    }

    /** Returns true if two Camelot codes are harmonically compatible (same, ±1 step, or relative major/minor). */
    fun isCompatible(from: String?, to: String?): Boolean {
        val a = parse(toCamelot(from)) ?: return false
        val b = parse(toCamelot(to)) ?: return false
        if (a.first == b.first) return true
        val diff = abs(a.first - b.first)
        val circular = minOf(diff, 12 - diff)
        return a.second == b.second && circular <= 1
    }

    /** Score from 0.0 (poor) to 1.0 (perfect harmonic & tempo match) for smart Autoplay ordering. */
    fun transitionScore(
        fromKey: String?,
        toKey: String?,
        fromBpm: Double?,
        toBpm: Double?,
    ): Double {
        var score = 0.0
        val a = parse(toCamelot(fromKey))
        val b = parse(toCamelot(toKey))
        if (a != null && b != null) {
            val diff = abs(a.first - b.first)
            val circular = minOf(diff, 12 - diff)
            score += when {
                a == b -> 0.55
                a.first == b.first -> 0.50
                a.second == b.second && circular == 1 -> 0.48
                a.second == b.second && circular == 2 -> 0.25
                else -> 0.05
            }
        } else {
            score += 0.25
        }
        if (fromBpm != null && toBpm != null && fromBpm > 0 && toBpm > 0) {
            val ratio = minOf(fromBpm, toBpm) / maxOf(fromBpm, toBpm)
            val doubleRatio = minOf(fromBpm * 2.0, toBpm) / maxOf(fromBpm * 2.0, toBpm)
            val halfRatio = minOf(fromBpm, toBpm * 2.0) / maxOf(fromBpm, toBpm * 2.0)
            val best = maxOf(ratio, doubleRatio, halfRatio)
            score += (best.coerceIn(0.6, 1.0) - 0.6) / 0.4 * 0.45
        } else {
            score += 0.22
        }
        return score.coerceIn(0.0, 1.0)
    }

    private fun parse(camelot: String?): Pair<Int, Char>? {
        if (camelot.isNullOrBlank() || camelot.length < 2) return null
        val mode = camelot.last()
        val num = camelot.dropLast(1).toIntOrNull() ?: return null
        if (num !in 1..12 || (mode != 'A' && mode != 'B')) return null
        return num to mode
    }
}
