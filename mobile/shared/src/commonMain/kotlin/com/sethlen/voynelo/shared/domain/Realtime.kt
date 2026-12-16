package com.sethlen.voynelo.shared.domain // pragma: allowlist secret

import kotlinx.serialization.Serializable

/**
 * Vehicle positions from GET /v1/vehicles/{providerId}/{feedId}.
 * Only markers with GPS coordinates are returned by the API; clients must never invent lat/lon.
 */
@Serializable
data class VehiclePositionsResponse(
    val providerId: String,
    val feedId: String,
    val freshness: String,
    /** ISO-8601 instant string when present. */
    val sourceTimestamp: String? = null,
    val receivedAt: String? = null,
    val vehicles: List<VehiclePosition> = emptyList(),
    val notes: List<String> = emptyList(),
)

@Serializable
data class VehiclePosition(
    val entityId: String,
    val tripId: String? = null,
    val routeId: String? = null,
    val vehicleId: String? = null,
    val vehicleLabel: String? = null,
    val lat: Double,
    val lon: Double,
    val bearing: Float? = null,
    val currentStopSequence: Int? = null,
    val stopId: String? = null,
    val currentStatus: String? = null,
    val freshness: String,
    val sourceTimestamp: String? = null,
)

/**
 * Service alerts (disruptions capability) from GET /v1/alerts/{providerId}/{feedId}.
 * OpenAPI names the path `/v1/alerts`; registry capability flag is `disruptions`.
 */
@Serializable
data class ServiceAlertsResponse(
    val providerId: String,
    val feedId: String,
    val freshness: String,
    val sourceTimestamp: String? = null,
    val receivedAt: String? = null,
    val alerts: List<ServiceAlert> = emptyList(),
    val notes: List<String> = emptyList(),
)

@Serializable
data class ServiceAlert(
    val entityId: String,
    val cause: String? = null,
    val effect: String? = null,
    val headerText: String? = null,
    val descriptionText: String? = null,
    val routeIds: List<String> = emptyList(),
    val stopIds: List<String> = emptyList(),
    val activeStart: String? = null,
    val activeEnd: String? = null,
    val freshness: String,
)
