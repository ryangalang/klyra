package com.music.bitchord.playback

import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.pow

/**
 * Standard ISO 10-band equalizer frequencies, AutoEQ profile importer,
 * and per-device EQ memory serialization (Speaker, Wired, Bluetooth, USB DAC).
 */
object TenBandEq {
    val BANDS_HZ = floatArrayOf(31f, 62f, 125f, 250f, 500f, 1_000f, 2_000f, 4_000f, 8_000f, 16_000f)
    val BAND_LABELS = listOf("31", "62", "125", "250", "500", "1k", "2k", "4k", "8k", "16k")
    const val MIN_GAIN_DB = -12f
    const val MAX_GAIN_DB = 12f

    /** Maps the legacy 7-band curve (`60, 150, 400, 1k, 2.5k, 6k, 14k`) onto the 10 ISO bands via log-freq interpolation. */
    fun migrateFromSevenBand(legacyGainsDb: List<Float>): FloatArray {
        val legacyHz = floatArrayOf(60f, 150f, 400f, 1_000f, 2_500f, 6_000f, 14_000f)
        if (legacyGainsDb.size != legacyHz.size) return FloatArray(BANDS_HZ.size)
        val pairs = legacyHz.indices.map { legacyHz[it] to legacyGainsDb[it] }
        return FloatArray(BANDS_HZ.size) { i ->
            interpolateLog(pairs, BANDS_HZ[i]).coerceIn(MIN_GAIN_DB, MAX_GAIN_DB)
        }
    }

    internal fun interpolateLog(points: List<Pair<Float, Float>>, targetHz: Float): Float {
        if (points.isEmpty()) return 0f
        if (targetHz <= points.first().first) return points.first().second
        if (targetHz >= points.last().first) return points.last().second
        val targetLog = ln(targetHz)
        for (i in 0 until points.lastIndex) {
            val (f0, g0) = points[i]
            val (f1, g1) = points[i + 1]
            if (targetHz in f0..f1) {
                val span = (ln(f1) - ln(f0)).takeIf { it > 0f } ?: return g0
                val t = (targetLog - ln(f0)) / span
                return g0 + (g1 - g0) * t
            }
        }
        return points.last().second
    }
}

data class TenBandEqProfile(
    val name: String = "Flat",
    val bandsDb: FloatArray = FloatArray(TenBandEq.BANDS_HZ.size),
    val qFactors: FloatArray = FloatArray(TenBandEq.BANDS_HZ.size) { 1.41f },
    val preampDb: Float = 0f,
    val bassBoostDb: Float = 0f,
    val loudnessEnabled: Boolean = false,
) {
    /** Projects the 10-band curve back onto Klyra's 7-band + 3-tone-pad DSP cascade for real-time audio. */
    fun toLegacySevenBandCurve(): List<Float> {
        val points = TenBandEq.BANDS_HZ.indices.map { TenBandEq.BANDS_HZ[it] to effectiveGainAt(it) }
        val targetHz = floatArrayOf(60f, 150f, 400f, 1_000f, 2_500f, 6_000f, 14_000f)
        return targetHz.map { hz -> TenBandEq.interpolateLog(points, hz).coerceIn(-12f, 12f) }
    }

    fun effectiveGainAt(index: Int): Float {
        val bassShelf = when (index) {
            0 -> bassBoostDb
            1 -> bassBoostDb * 0.72f
            2 -> bassBoostDb * 0.35f
            else -> 0f
        }
        val loudnessContour = if (loudnessEnabled) {
            when (index) {
                0, 1 -> 2.5f
                8, 9 -> 2.0f
                else -> 0f
            }
        } else {
            0f
        }
        return (bandsDb.getOrElse(index) { 0f } + bassShelf + loudnessContour)
            .coerceIn(TenBandEq.MIN_GAIN_DB, TenBandEq.MAX_GAIN_DB)
    }

    /** Compact, dependency-free persistence string for per-device SharedPreferences storage. */
    fun serialize(): String {
        val safeName = name.replace("|", " ").replace(",", " ").trim().ifEmpty { "Custom" }
        val bands = bandsDb.joinToString(",") { formatTwoDecimals(it) }
        val qs = qFactors.joinToString(",") { formatTwoDecimals(it) }
        return "$safeName|$bands|$qs|${formatTwoDecimals(preampDb)}|${formatTwoDecimals(bassBoostDb)}|$loudnessEnabled"
    }

    private fun formatTwoDecimals(value: Float): String {
        val scaled = kotlin.math.round(value * 100f).toInt()
        val sign = if (scaled < 0) "-" else ""
        val absScaled = kotlin.math.abs(scaled)
        val whole = absScaled / 100
        val frac = (absScaled % 100).toString().padStart(2, '0')
        return "$sign$whole.$frac"
    }

    override fun equals(other: Any?): Boolean = other is TenBandEqProfile &&
        name == other.name &&
        bandsDb.contentEquals(other.bandsDb) &&
        qFactors.contentEquals(other.qFactors) &&
        preampDb == other.preampDb &&
        bassBoostDb == other.bassBoostDb &&
        loudnessEnabled == other.loudnessEnabled

    override fun hashCode(): Int {
        var r = name.hashCode()
        r = 31 * r + bandsDb.contentHashCode()
        r = 31 * r + qFactors.contentHashCode()
        r = 31 * r + preampDb.hashCode()
        r = 31 * r + bassBoostDb.hashCode()
        r = 31 * r + loudnessEnabled.hashCode()
        return r
    }

    companion object {
        fun deserialize(raw: String?): TenBandEqProfile? {
            if (raw.isNullOrBlank()) return null
            val parts = raw.split('|')
            if (parts.size < 6) return null
            val bands = parts[1].split(',').mapNotNull { it.toFloatOrNull() }
            val qs = parts[2].split(',').mapNotNull { it.toFloatOrNull() }
            if (bands.size != TenBandEq.BANDS_HZ.size) return null
            return TenBandEqProfile(
                name = parts[0],
                bandsDb = bands.toFloatArray(),
                qFactors = if (qs.size == TenBandEq.BANDS_HZ.size) qs.toFloatArray() else FloatArray(TenBandEq.BANDS_HZ.size) { 1.41f },
                preampDb = parts[3].toFloatOrNull() ?: 0f,
                bassBoostDb = parts[4].toFloatOrNull() ?: 0f,
                loudnessEnabled = parts[5].toBooleanStrictOrNull() ?: false,
            )
        }
    }
}

/**
 * Parses AutoEQ headphone correction files in both GraphicEQ and ParametricEQ formats.
 */
object AutoEqParser {
    private val GRAPHIC_PAIR = Regex("""(\d+(?:\.\d+)?)\s+(-?\d+(?:\.\d+)?)""")
    private val PREAMP = Regex("""(?im)^Preamp:\s*(-?\d+(?:\.\d+)?)\s*dB""")
    private val FILTER_LINE = Regex(
        """(?im)^Filter\s+\d+:\s*ON\s+(PK|LS|HS|LSC|HSC)\s+Fc\s+(\d+(?:\.\d+)?)\s*Hz\s+Gain\s+(-?\d+(?:\.\d+)?)\s*dB(?:\s+Q\s+(\d+(?:\.\d+)?))?""",
    )

    fun parse(text: String, profileName: String = "AutoEQ"): TenBandEqProfile? {
        if (text.isBlank()) return null
        val trimmed = text.trim()
        return if (trimmed.contains("GraphicEQ:", ignoreCase = true)) {
            parseGraphicEq(trimmed, profileName)
        } else {
            parseParametricEq(trimmed, profileName)
        }
    }

    private fun parseGraphicEq(text: String, profileName: String): TenBandEqProfile? {
        val payload = text.substringAfter("GraphicEQ:", "").ifBlank { return null }
        val points = GRAPHIC_PAIR.findAll(payload)
            .mapNotNull { m ->
                val hz = m.groupValues[1].toFloatOrNull() ?: return@mapNotNull null
                val db = m.groupValues[2].toFloatOrNull() ?: return@mapNotNull null
                hz to db
            }
            .sortedBy { it.first }
            .toList()
        if (points.isEmpty()) return null
        val mapped = FloatArray(TenBandEq.BANDS_HZ.size) { i ->
            TenBandEq.interpolateLog(points, TenBandEq.BANDS_HZ[i]).coerceIn(TenBandEq.MIN_GAIN_DB, TenBandEq.MAX_GAIN_DB)
        }
        val peak = mapped.maxOrNull()?.coerceAtLeast(0f) ?: 0f
        return TenBandEqProfile(name = profileName, bandsDb = mapped, preampDb = -peak)
    }

    private fun parseParametricEq(text: String, profileName: String): TenBandEqProfile? {
        val filters = FILTER_LINE.findAll(text).mapNotNull { m ->
            val type = m.groupValues[1].uppercase()
            val fc = m.groupValues[2].toFloatOrNull() ?: return@mapNotNull null
            val gain = m.groupValues[3].toFloatOrNull() ?: return@mapNotNull null
            val q = m.groupValues[4].toFloatOrNull() ?: 1.0f
            Triple(type, fc, gain to q)
        }.toList()
        if (filters.isEmpty()) return null
        val bands = FloatArray(TenBandEq.BANDS_HZ.size)
        val qs = FloatArray(TenBandEq.BANDS_HZ.size) { 1.41f }
        for (i in TenBandEq.BANDS_HZ.indices) {
            val fTarget = TenBandEq.BANDS_HZ[i]
            var sumDb = 0f
            var closestDist = Float.MAX_VALUE
            var closestQ = 1.41f
            for ((type, fc, gainAndQ) in filters) {
                val (gain, q) = gainAndQ
                val logDist = abs(ln(fTarget / fc))
                val contribution = when (type) {
                    "LS", "LSC" -> if (fTarget <= fc) gain else gain * 0.5f.pow(logDist * 2.4f)
                    "HS", "HSC" -> if (fTarget >= fc) gain else gain * 0.5f.pow(logDist * 2.4f)
                    else -> {
                        val bw = (1.1f / q.coerceIn(0.25f, 8f))
                        gain / (1f + (logDist / bw).pow(2))
                    }
                }
                sumDb += contribution
                if (logDist < closestDist) {
                    closestDist = logDist
                    closestQ = q
                }
            }
            bands[i] = sumDb.coerceIn(TenBandEq.MIN_GAIN_DB, TenBandEq.MAX_GAIN_DB)
            qs[i] = closestQ.coerceIn(0.3f, 8f)
        }
        val explicitPreamp = PREAMP.find(text)?.groupValues?.get(1)?.toFloatOrNull()
        val computedPreamp = -(bands.maxOrNull()?.coerceAtLeast(0f) ?: 0f)
        return TenBandEqProfile(
            name = profileName,
            bandsDb = bands,
            qFactors = qs,
            preampDb = explicitPreamp ?: computedPreamp,
        )
    }
}
