package app.klyra.shared

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Conflict-safe monthly Replay stats sync across Android and Windows.
 *
 * Each device writes exclusively to its own key (`stats:YYYY-MM:<deviceId>`),
 * preventing concurrent overwrites. Reading the year merges all device buckets
 * additively into one unified Klyra Replay summary.
 */
object ReplayStatsSync {
    const val RECORD_KIND = "stats_month"

    @Serializable
    data class MonthStatsRecord(
        val yearMonth: String,
        val deviceId: String,
        val totalMs: Long = 0L,
        val trackMs: Map<String, Long> = emptyMap(),
        val artistMs: Map<String, Long> = emptyMap(),
        val dailyMs: Map<String, Long> = emptyMap(),
        val updatedAtMs: Long = 0L,
    )

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun recordId(yearMonth: String, deviceId: String): String =
        "stats:${yearMonth.trim()}:${deviceId.trim()}"

    fun toCloudRecord(stats: MonthStatsRecord, revision: Long = 0L): CloudRecord =
        CloudRecord(
            id = recordId(stats.yearMonth, stats.deviceId),
            kind = RECORD_KIND,
            payload = json.encodeToString(stats),
            revision = revision,
            deleted = false,
        )

    fun decode(record: CloudRecord): MonthStatsRecord? =
        if (record.kind != RECORD_KIND || record.deleted) null
        else runCatching { json.decodeFromString<MonthStatsRecord>(record.payload) }.getOrNull()

    /** Merges all devices' monthly buckets for the same [yearMonth] into one additive summary. */
    fun mergeByMonth(records: List<MonthStatsRecord>): Map<String, MonthStatsRecord> =
        records.groupBy { it.yearMonth }.mapValues { (ym, group) ->
            val tracks = mutableMapOf<String, Long>()
            val artists = mutableMapOf<String, Long>()
            val daily = mutableMapOf<String, Long>()
            var total = 0L
            var newest = 0L
            for (r in group) {
                total += r.totalMs
                if (r.updatedAtMs > newest) newest = r.updatedAtMs
                r.trackMs.forEach { (k, v) -> tracks[k] = (tracks[k] ?: 0L) + v }
                r.artistMs.forEach { (k, v) -> artists[k] = (artists[k] ?: 0L) + v }
                r.dailyMs.forEach { (k, v) -> daily[k] = (daily[k] ?: 0L) + v }
            }
            MonthStatsRecord(
                yearMonth = ym,
                deviceId = "unified",
                totalMs = total,
                trackMs = tracks,
                artistMs = artists,
                dailyMs = daily,
                updatedAtMs = newest,
            )
        }
}
