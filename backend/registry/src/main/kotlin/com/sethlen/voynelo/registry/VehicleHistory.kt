package com.sethlen.voynelo.registry // pragma: allowlist secret

import java.time.Instant

/**
 * Public vehicle position sample for bounded historical retention.
 * lat/lon null when the feed omitted GPS — never invent coordinates.
 */
data class PublicVehicleHistorySample(
    val providerId: String,
    val feedId: String,
    val entityId: String,
    val vehicleId: String?,
    val vehicleLabel: String?,
    val tripExternalId: String?,
    val routeExternalId: String?,
    val latitude: Double?,
    val longitude: Double?,
    val bearing: Float?,
    val freshness: String,
    val sourceTimestamp: Instant?,
    val receivedAt: Instant,
)

interface VehicleHistoryRecorder {
    fun record(samples: List<PublicVehicleHistorySample>)

    /** Deletes rows older than [retentionDays]; returns deleted count. */
    fun purgeOlderThanDays(retentionDays: Int): Int
}

/** Default no-op for unit tests and modules without JDBC. */
class NoOpVehicleHistoryRecorder : VehicleHistoryRecorder {
    override fun record(samples: List<PublicVehicleHistorySample>) = Unit

    override fun purgeOlderThanDays(retentionDays: Int): Int = 0
}
