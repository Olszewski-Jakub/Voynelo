package com.sethlen.voynelo.routing // pragma: allowlist secret

import java.time.Instant

/**
 * Boundary for journey planning. Phase 0 establishes the contract only;
 * Phase 3 wires OpenTripPlanner GraphQL and returns real itineraries.
 */
interface RoutingEngine {
    fun health(): RoutingEngineHealth

    fun plan(request: JourneyPlanRequest): JourneyPlanResult
}

data class JourneyPlanRequest(
    val fromLat: Double,
    val fromLon: Double,
    val toLat: Double,
    val toLon: Double,
    val departAt: Instant? = null,
    val arriveBy: Instant? = null,
)

sealed class JourneyPlanResult {
    data class Itineraries(val itineraries: List<JourneyItinerary>) : JourneyPlanResult()

    data class NoRoute(val reason: String) : JourneyPlanResult()

    data class Unavailable(val reason: String) : JourneyPlanResult()
}

data class JourneyItinerary(
    val durationSeconds: Long,
    val legs: List<JourneyLeg>,
    val startTime: String? = null,
    val endTime: String? = null,
    val numberOfTransfers: Int? = null,
)

data class JourneyLeg(
    val mode: String,
    val fromName: String?,
    val toName: String?,
    val durationSeconds: Long,
    val routeShortName: String? = null,
    val startTime: String? = null,
    val endTime: String? = null,
    /** OTP graph gtfsId when OTP returns a route. Not rewritten into a canonical id. */
    val routeId: String? = null,
    /** OTP graph trip gtfsId when OTP returns a trip. Not rewritten into a canonical id. */
    val tripId: String? = null,
    val fromStopId: String? = null,
    val toStopId: String? = null,
    /** OTP leg geometry decoded to lat/lon. Empty when OTP omitted or the encoding was unusable. */
    val geometry: List<JourneyGeometryPoint> = emptyList(),
    val geometryTruncated: Boolean = false, // pragma: allowlist secret
)

data class JourneyGeometryPoint(
    val lat: Double,
    val lon: Double,
)

data class RoutingEngineHealth(
    val available: Boolean,
    val engine: String,
    val detail: String,
    val checkedAt: Instant = Instant.now(),
)
