package com.sethlen.voynelo.shared.data.local // pragma: allowlist secret

import com.sethlen.voynelo.shared.domain.ScheduleDataSource // pragma: allowlist secret

/**
 * Offline / stale thresholds for last-fetched nearby and departures payloads.
 *
 * Soft TTL → [ScheduleDataSource.CACHE]; between soft and hard → [ScheduleDataSource.STALE];
 * beyond hard → miss (do not serve). Never fabricates coordinates or ETAs.
 */
data class ScheduleCachePolicy(
    val nearbySoftTtlMs: Long = DEFAULT_NEARBY_SOFT_TTL_MS,
    val nearbyHardTtlMs: Long = DEFAULT_NEARBY_HARD_TTL_MS,
    val departuresSoftTtlMs: Long = DEFAULT_DEPARTURES_SOFT_TTL_MS,
    val departuresHardTtlMs: Long = DEFAULT_DEPARTURES_HARD_TTL_MS,
) {
    init {
        require(nearbySoftTtlMs >= 0 && nearbyHardTtlMs >= nearbySoftTtlMs)
        require(departuresSoftTtlMs >= 0 && departuresHardTtlMs >= departuresSoftTtlMs)
    }

    fun classifyNearby(
        fetchedAtEpochMs: Long,
        nowEpochMs: Long,
    ): ScheduleDataSource? = classify(fetchedAtEpochMs, nowEpochMs, nearbySoftTtlMs, nearbyHardTtlMs)

    fun classifyDepartures(
        fetchedAtEpochMs: Long,
        nowEpochMs: Long,
    ): ScheduleDataSource? = classify(fetchedAtEpochMs, nowEpochMs, departuresSoftTtlMs, departuresHardTtlMs)

    companion object {
        const val DEFAULT_NEARBY_SOFT_TTL_MS = 5L * 60_000L
        const val DEFAULT_NEARBY_HARD_TTL_MS = 60L * 60_000L
        const val DEFAULT_DEPARTURES_SOFT_TTL_MS = 60_000L
        const val DEFAULT_DEPARTURES_HARD_TTL_MS = 30L * 60_000L

        fun classify(
            fetchedAtEpochMs: Long,
            nowEpochMs: Long,
            softTtlMs: Long,
            hardTtlMs: Long,
        ): ScheduleDataSource? {
            val age = nowEpochMs - fetchedAtEpochMs
            if (age < 0L) {
                // Clock skew: still serve as cache; never invent replacement data.
                return ScheduleDataSource.CACHE
            }
            return when {
                age <= softTtlMs -> ScheduleDataSource.CACHE
                age <= hardTtlMs -> ScheduleDataSource.STALE
                else -> null
            }
        }
    }
}
