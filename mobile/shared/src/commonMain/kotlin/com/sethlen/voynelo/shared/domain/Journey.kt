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
    val startTime: String? = null,
    val endTime: String? = null,
    val numberOfTransfers: Int? = null,
    val estimatedEndTime: String? = null,
    val estimatedDurationSeconds: Long? = null,
    val estimatedMissesArriveBy: Boolean? = null,
)

@Serializable
data class JourneyIntermediateStop(
    val id: String,
    val name: String,
    val stopSequence: Int,
    val arrivalTime: String? = null,
    val departureTime: String? = null,
    val translatedStopName: String? = null,
    val platformCode: String? = null,
    val stopHeadsign: String? = null,
    val delaySeconds: Int? = null,
    val freshness: String? = null,
    val estimatedArrivalAt: String? = null,
    val estimatedDepartureAt: String? = null,
    val stopCode: String? = null,
    val pickupType: Int? = null,
    val dropOffType: Int? = null,
    val timepoint: Int? = null,
    val plannedArrivalAt: String? = null,
    val plannedDepartureAt: String? = null,
    val lat: Double? = null,
    val lon: Double? = null,
    val provenance: String? = null,
    val sourceTimestamp: String? = null,
    val receivedAt: String? = null,
)

@Serializable
data class JourneyLeg(
    val mode: String,
    val fromName: String? = null,
    val toName: String? = null,
    val durationSeconds: Long,
    val routeShortName: String? = null,
    val startTime: String? = null,
    val endTime: String? = null,
    val routeId: String? = null,
    val tripId: String? = null,
    val canonicalTripId: String? = null,
    val fromStopId: String? = null,
    val toStopId: String? = null,
    val geometry: List<JourneyGeometryPoint> = emptyList(),
    val geometryTruncated: Boolean = false, // pragma: allowlist secret
    val serviceDate: String? = null,
    val freshness: String? = null,
    val delaySeconds: Int? = null,
    val estimatedStartTime: String? = null,
    val estimatedEndTime: String? = null,
    val operatesOnServiceDate: Boolean? = null,
    val sourceTimestamp: String? = null,
    val receivedAt: String? = null,
    val fromPlatformCode: String? = null,
    val toPlatformCode: String? = null,
    val fromStopCode: String? = null,
    val toStopCode: String? = null,
    val fromStopHeadsign: String? = null,
    val toStopHeadsign: String? = null,
    val fromArrivalTime: String? = null,
    val fromDepartureTime: String? = null,
    val toArrivalTime: String? = null,
    val toDepartureTime: String? = null,
    val fromPlannedArrivalAt: String? = null,
    val fromPlannedDepartureAt: String? = null,
    val toPlannedArrivalAt: String? = null,
    val toPlannedDepartureAt: String? = null,
    val fromTranslatedStopName: String? = null,
    val toTranslatedStopName: String? = null,
    val intermediateStops: List<JourneyIntermediateStop>? = null,
    val intermediateStopsTruncated: Boolean? = null,
    val headsign: String? = null,
    val routeLongName: String? = null,
    val provenance: String? = null,
    val timeZone: String? = null,
    val color: String? = null,
    val textColor: String? = null,
    val agencyName: String? = null,
    val agencyUrl: String? = null,
    val agencyLang: String? = null,
    val tripShortName: String? = null,
    val directionId: Int? = null,
    val fromPickupType: Int? = null,
    val fromDropOffType: Int? = null,
    val toPickupType: Int? = null,
    val toDropOffType: Int? = null,
    val blockId: String? = null,
    val fromTimepoint: Int? = null,
    val toTimepoint: Int? = null,
    val wheelchairAccessible: Int? = null,
    val bikesAllowed: Int? = null,
    val serviceException: Int? = null,
    val serviceDays: List<String>? = null,
    val serviceStartDate: String? = null,
    val serviceEndDate: String? = null,
    val addedServiceDates: List<String>? = null,
    val removedServiceDates: List<String>? = null,
    val serviceExceptionsTruncated: Boolean? = null,
    val fromLat: Double? = null,
    val fromLon: Double? = null,
    val toLat: Double? = null,
    val toLon: Double? = null,
    val fromCanonicalStopId: String? = null,
    val toCanonicalStopId: String? = null,
    val canonicalRouteId: String? = null,
    val routeExternalId: String? = null,
    val providerId: String? = null,
    val feedId: String? = null,
)

/** Published stop coordinates only when both values are finite and inside the geographic range. */
fun publishedStopCoordinate(lat: Double?, lon: Double?): Pair<Double, Double>? {
    if (lat == null || lon == null) return null
    if (!lat.isFinite() || !lon.isFinite()) return null
    if (lat !in -90.0..90.0 || lon !in -180.0..180.0) return null
    return lat to lon
}

/** Published planner timezone. Blank or missing stays absent. */
fun publishedPlannerTimeZone(raw: String?): String? =
    raw?.trim()?.takeIf { it.isNotEmpty() }

/**
 * Shared published timezone for an itinerary clock.
 * Mixed or missing leg timezones stay absent.
 */
fun itineraryClockTimeZone(itinerary: JourneyItinerary): String? {
    val published = itinerary.legs.mapNotNull { publishedPlannerTimeZone(it.timeZone) }.distinct()
    return published.singleOrNull()
}

@Serializable
data class JourneyGeometryPoint(
    val lat: Double,
    val lon: Double,
)
