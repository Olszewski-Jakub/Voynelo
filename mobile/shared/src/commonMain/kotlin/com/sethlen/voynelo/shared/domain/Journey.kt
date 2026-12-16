package com.sethlen.voynelo.shared.domain // pragma: allowlist secret

import kotlinx.serialization.Serializable

/** Honest journey-plan statuses from POST /v1/journeys/plan. */
object JourneyStatus {
    const val ITINERARIES = "ITINERARIES"
    const val NO_ROUTE = "NO_ROUTE"
    const val UNAVAILABLE = "UNAVAILABLE"
}

@Serializable
data class JourneyPlanRequest(
    val fromLat: Double,
    val fromLon: Double,
    val toLat: Double,
    val toLon: Double,
    val departAt: String? = null,
    val arriveBy: String? = null,
)

@Serializable
data class JourneyPlanResponse(
    val status: String,
    val itineraries: List<JourneyItinerary> = emptyList(),
    val reason: String? = null,
)

@Serializable
data class JourneyItinerary(
    val durationSeconds: Long,
    val legs: List<JourneyLeg> = emptyList(),
)

@Serializable
data class JourneyLeg(
    val mode: String,
    val fromName: String? = null,
    val toName: String? = null,
    val durationSeconds: Long,
)
