package com.sethlen.voynelo.shared.domain // pragma: allowlist secret

/** Maps a viewport payload onto the feed-scoped vehicle model used by existing UI. */
fun BboxVehiclePositionsResponse.toVehiclePositions(
    providerIds: Collection<String>? = null,
): VehiclePositionsResponse {
    val allowed = providerIds?.toSet()
    val scopedVehicles =
        if (allowed == null) {
            vehicles
        } else {
            vehicles.filter { it.providerId in allowed }
        }
    val scopedFeeds =
        if (allowed == null) {
            feeds
        } else {
            feeds.filter { it.providerId in allowed }
        }
    val lead = scopedFeeds.firstOrNull()
    return VehiclePositionsResponse(
        providerId = lead?.providerId ?: "viewport",
        feedId = lead?.feedId ?: "vehicle-positions",
        freshness = freshness,
        sourceTimestamp = lead?.sourceTimestamp,
        receivedAt = lead?.receivedAt,
        vehicles = scopedVehicles.map { it.toVehiclePosition() },
        notes = notes,
    )
}

/** Maps GET /v1/disruptions onto the existing alerts UI model. */
fun DisruptionsResponse.toServiceAlerts(
    providerIds: Collection<String>? = null,
): ServiceAlertsResponse {
    val allowed = providerIds?.toSet()
    val scopedAlerts =
        if (allowed == null) {
            alerts
        } else {
            alerts.filter { it.providerId in allowed }
        }
    val scopedFeeds =
        if (allowed == null) {
            feeds
        } else {
            feeds.filter { it.providerId in allowed }
        }
    val lead = scopedFeeds.firstOrNull()
    return ServiceAlertsResponse(
        providerId = lead?.providerId ?: "disruptions",
        feedId = lead?.feedId ?: "service-alerts",
        freshness = freshness,
        sourceTimestamp = lead?.sourceTimestamp,
        receivedAt = lead?.receivedAt,
        alerts = scopedAlerts.map { it.toServiceAlert() },
        notes = notes,
    )
}
