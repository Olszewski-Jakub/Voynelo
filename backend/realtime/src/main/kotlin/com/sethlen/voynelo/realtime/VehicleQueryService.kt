package com.sethlen.voynelo.realtime // pragma: allowlist secret

import com.sethlen.voynelo.domain.CanonicalId // pragma: allowlist secret
import com.sethlen.voynelo.domain.FreshnessState // pragma: allowlist secret
import org.springframework.stereotype.Service

/**
 * Returns vehicle positions that include GPS coordinates only.
 * Entities without a position are omitted — never invent map markers.
 */
@Service
class VehicleQueryService(
    private val store: RealtimeFeedStore,
) {
    fun positions(
        providerId: String,
        feedId: String,
    ): VehiclePositionsResponse {
        val feed =
            store.get(providerId, feedId)
                ?: return VehiclePositionsResponse(
                    providerId = providerId,
                    feedId = feedId,
                    freshness = FreshnessState.UNKNOWN.name,
                    sourceTimestamp = null,
                    receivedAt = null,
                    vehicles = emptyList(),
                    notes =
                        listOf(
                            "No GTFS-RT vehicle-positions feed loaded for this provider/feed.",
                            "Live NTA polling is disabled; synthetic local packs only.",
                        ),
                )

        val staticFeed = feed.staticFeedRef ?: "schedules"
        val markers =
            if (feed.freshness == FreshnessState.STALE) {
                emptyList()
            } else {
                feed.vehicles.mapNotNull { vehicle ->
                    val pos = vehicle.position ?: return@mapNotNull null
                    VehiclePositionDto(
                        entityId = vehicle.entityId,
                        tripId =
                            vehicle.tripExternalId?.let {
                                CanonicalId.of(providerId, staticFeed, it).value
                            },
                        routeId =
                            vehicle.routeExternalId?.let {
                                CanonicalId.of(providerId, staticFeed, it).value
                            },
                        vehicleId = vehicle.vehicleId,
                        vehicleLabel = vehicle.vehicleLabel,
                        lat = pos.latitude,
                        lon = pos.longitude,
                        bearing = vehicle.bearing,
                        currentStopSequence = vehicle.currentStopSequence,
                        stopId =
                            vehicle.stopExternalId?.let {
                                CanonicalId.of(providerId, staticFeed, it).value
                            },
                        currentStatus = vehicle.currentStatus,
                        freshness = feed.freshness.name,
                        sourceTimestamp = vehicle.entityTimestamp ?: feed.headerTimestamp,
                    )
                }
            }

        val omittedWithoutGps = feed.vehicles.count { it.position == null }
        val notes =
            buildList {
                add("Positions come from trusted local GTFS-RT protobuf only; live coverage is not claimed.")
                if (feed.freshness == FreshnessState.STALE) {
                    add("Feed marked STALE against proposedMaxAgeSeconds; vehicle markers withheld.")
                }
                if (omittedWithoutGps > 0) {
                    add("$omittedWithoutGps vehicle entit(y/ies) omitted because GPS position was absent.")
                }
            }

        return VehiclePositionsResponse(
            providerId = providerId,
            feedId = feedId,
            freshness = feed.freshness.name,
            sourceTimestamp = feed.headerTimestamp,
            receivedAt = feed.receivedAt,
            vehicles = markers,
            notes = notes,
        )
    }
}
