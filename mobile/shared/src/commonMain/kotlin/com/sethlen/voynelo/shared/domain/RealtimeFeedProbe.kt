package com.sethlen.voynelo.shared.domain // pragma: allowlist secret

/**
 * Detects an unloaded GTFS-RT feed from API fields only.
 * An empty loaded feed is not treated as missing.
 */
object RealtimeFeedProbe {
    fun isUnloaded(
        freshness: String,
        sourceTimestamp: String?,
        notes: List<String>,
    ): Boolean {
        val unknown = freshness.equals("UNKNOWN", ignoreCase = true)
        val noSource = sourceTimestamp.isNullOrBlank()
        val missing = notes.any { it.startsWith("No GTFS-RT") }
        return unknown && noSource && missing
    }

    fun isUnloaded(response: VehiclePositionsResponse): Boolean =
        isUnloaded(response.freshness, response.sourceTimestamp, response.notes)

    fun isUnloaded(response: ServiceAlertsResponse): Boolean =
        isUnloaded(response.freshness, response.sourceTimestamp, response.notes)

    fun isUnloaded(response: DisruptionsResponse): Boolean {
        val unknown = response.freshness.equals("UNKNOWN", ignoreCase = true)
        val noFeeds = response.feeds.isEmpty()
        val missing = response.notes.any { it.startsWith("No GTFS-RT") || it.contains("unavailable, not all-clear") }
        return unknown && noFeeds && missing
    }

    fun isUnloaded(response: BboxVehiclePositionsResponse): Boolean {
        val unknown = response.freshness.equals("UNKNOWN", ignoreCase = true)
        val noFeeds = response.feeds.isEmpty()
        val missing = response.notes.any { it.startsWith("No GTFS-RT") }
        return unknown && noFeeds && missing
    }
}
