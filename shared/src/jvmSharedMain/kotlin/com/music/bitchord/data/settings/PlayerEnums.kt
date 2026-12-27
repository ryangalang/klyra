package com.music.bitchord.data.settings

/**
 * Stream bitrate ceiling on the YouTube fallback path — MEDIUM, HIGH and
 * LOSSLESS all mean "whatever the best available Opus format is" there; what
 * actually tells them apart is which other sources are allowed to answer
 * *before* YouTube gets asked. That part is [permits], and the rungs read:
 *
 * - [LOSSLESS] — the user's own addons and JioSaavn both asked.
 * - [HIGH] — the addons skipped, JioSaavn asked.
 * - [MEDIUM] and [LOW] — both skipped; YouTube's own Opus ladder is all there
 *   is, capped at [maxKbps].
 *
 * [hourly] is what the ceiling costs in data over an hour of listening, which
 * is the only part of this a user actually cares about on a metered plan.
 */
enum class AudioQuality(
    val maxKbps: Int,
    val label: String,
    val detail: String,
    val hourly: String,
) {
    LOW(64, "Low", "~64 kbps · smallest download", "29 MB/hr"),
    MEDIUM(Int.MAX_VALUE, "Medium", "Best available · ~171 kbps Opus", "77 MB/hr"),
    HIGH(Int.MAX_VALUE, "High", "JioSaavn up to 320kbps, YouTube fallback", "144 MB/hr"),
    LOSSLESS(Int.MAX_VALUE, "Lossless", "Your addons + JioSaavn, bit-exact where available", "300+ MB/hr"),
    ;
}

/** The surface that was last open inside the expanded player. */
enum class LastPlayerScreen {
    MAIN,
    LYRICS,
    QUEUE,
}

/**
 * Exactly three Now Playing layouts:
 * 1. [LIQUID_GLASS] — Original Klyra UI (DEFAULT, completely untouched).
 * 2. [ART_ORBITAL] — Art Mode – Orbital Thumb Hub (Optional).
 * 3. [GIANT_MOON_VINYL] — Giant Moon Vinyl Mode (Optional).
 */
enum class NowPlayingStyle(
    val label: String,
    val shortLabel: String,
    val description: String,
) {
    LIQUID_GLASS(
        label = "Original Klyra UI",
        shortLabel = "Original",
        description = "Default Klyra frosted-glass player, preserved untouched.",
    ),
    ART_ORBITAL(
        label = "Art Mode – Orbital Thumb Hub",
        shortLabel = "Art Mode",
        description = "Full-bleed artwork with orbital controls & rotary volume ring.",
    ),
    GIANT_MOON_VINYL(
        label = "Giant Moon Vinyl Mode",
        shortLabel = "Vinyl",
        description = "Oversized left-anchored vinyl disc, tonearm & dual-line lyrics.",
    ),
    ;

    companion object {
        /** Safe migration for persisted preferences from older builds. */
        fun fromStored(raw: String?): NowPlayingStyle = when (raw) {
            ART_ORBITAL.name -> ART_ORBITAL
            GIANT_MOON_VINYL.name, "VINYL_TURNTABLE" -> GIANT_MOON_VINYL
            else -> LIQUID_GLASS
        }
    }
}
