package com.sethlen.voynelo.realtime // pragma: allowlist secret

import com.sethlen.voynelo.domain.FreshnessState // pragma: allowlist secret
import com.sethlen.voynelo.registry.PublicVehicleHistorySample // pragma: allowlist secret
import java.time.Instant
import java.time.LocalDate

data class ParsedRtFeed(
    val providerId: String,
    val feedId: String,
    val entityType: String?,
    val staticFeedRef: String?,
    val sourceUri: String,
    val headerTimestamp: Instant?,
    val receivedAt: Instant,
    val maxAgeSeconds: Int?,
    val freshness: FreshnessState,
    val tripUpdates: List<TripUpdateObservation>,
    val vehicles: List<VehicleObservation>,
    val alerts: List<AlertObservation>,
)

data class TripUpdateObservation(
    val entityId: String,
    val tripExternalId: String,
    val routeExternalId: String?,
    val startDate: LocalDate?,
    val scheduleRelationship: String,
    val stopTimeUpdates: List<StopTimeUpdateObservation>,
    val entityTimestamp: Instant?,
)

data class StopTimeUpdateObservation(
    val stopExternalId: String?,
    val stopSequence: Int?,
    val arrivalDelaySeconds: Int?,
    val departureDelaySeconds: Int?,
    val scheduleRelationship: String?,
)

data class VehicleObservation(
    val entityId: String,
    val tripExternalId: String?,
    val routeExternalId: String?,
    val startDate: LocalDate?,
    val vehicleId: String?,
    val vehicleLabel: String?,
    /** Null when the feed omitted GPS — never invent coordinates. */
    val position: VehiclePositionObservation?,
    val bearing: Float?,
    val currentStopSequence: Int?,
    val stopExternalId: String?,
    val currentStatus: String?,
    val entityTimestamp: Instant?,
)

data class VehiclePositionObservation(
    val latitude: Double,
    val longitude: Double,
)

data class AlertObservation(
    val entityId: String,
    val cause: String?,
    val effect: String?,
    val headerText: String?,
    val descriptionText: String?,
    val informedRouteExternalIds: List<String>,
    val informedStopExternalIds: List<String>,
    val activeStart: Instant?,
    val activeEnd: Instant?,
    val activePeriods: List<AlertActivePeriod> = emptyList(),
)

data class AlertActivePeriod(
    val start: Instant?,
    val end: Instant?,
)

data class VehiclePositionsResponse(
    val providerId: String,
    val feedId: String,
    val freshness: String,
    val sourceTimestamp: Instant?,
    val receivedAt: Instant?,
    val vehicles: List<VehiclePositionDto>,
    val notes: List<String>,
)

data class VehiclePositionDto(
    val entityId: String,
    val tripId: String?,
    val routeId: String?,
    val vehicleId: String?,
    val vehicleLabel: String?,
    val lat: Double,
    val lon: Double,
    val bearing: Float?,
    val currentStopSequence: Int?,
    val stopId: String?,
    val currentStatus: String?,
    val freshness: String,
    val sourceTimestamp: Instant?,
    /** Published route short name when the schedule match is unique. Null otherwise. */
    val routeShortName: String? = null,
    /** Published route long name when the schedule match exists. Blank or missing stays null. */
    val routeLongName: String? = null,
    /** Stable mode from the published route type. Null when unknown or unmatched. */
    val mode: String? = null,
    /** Published trip headsign. Null when the trip is unmatched or the headsign is blank. */
    val headsign: String? = null,
    /** Agency timezone from the matched schedule. Null when unmatched. */
    val timeZone: String? = null,
    /** Data origin of the GPS observation. */
    val provenance: String? = null,
    /** Published GTFS route_color when the schedule match exists. Blank or invalid stays null. */
    val color: String? = null,
    /** Published GTFS route_text_color when the schedule match exists. Blank or invalid stays null. */
    val textColor: String? = null,
    /** Published GTFS trip short name when the trip match exists. Blank or missing stays null. */
    val tripShortName: String? = null,
    /** Published agency name when the schedule match exists. Blank or missing stays null. */
    val agencyName: String? = null,
    /** Published agency URL when the schedule match exists and the URL is http or https. Blank, missing, and other schemes stay null. */
    val agencyUrl: String? = null,
    /** Published GTFS agency_lang when the schedule match exists. Blank, missing, or whitespace stays null. */
    val agencyLang: String? = null,
)

data class ServiceAlertsResponse(
    val providerId: String,
    val feedId: String,
    val freshness: String,
    val sourceTimestamp: Instant?,
    val receivedAt: Instant?,
    val alerts: List<ServiceAlertDto>,
    val notes: List<String>,
)

data class ServiceAlertDto(
    val entityId: String,
    val cause: String?,
    val effect: String?,
    val headerText: String?,
    val descriptionText: String?,
    val routeIds: List<String>,
    val stopIds: List<String>,
    val activeStart: Instant?,
    val activeEnd: Instant?,
    val freshness: String,
    /** Feed header timestamp for this alert observation. Null when the feed did not publish one. */
    val sourceTimestamp: Instant? = null,
    val receivedAt: Instant? = null,
    /** Data origin of the alert observation. */
    val provenance: String? = null,
    /** Informed routes with published schedule identity when the schedule match exists. */
    val informedRoutes: List<AlertInformedRoute> = emptyList(),
    /** Informed stops with a published name when the schedule match exists. */
    val informedStops: List<AlertInformedStop> = emptyList(),
)

data class RealtimeFeedSummary(
    val providerId: String,
    val feedId: String,
    val freshness: String,
    val sourceTimestamp: Instant?,
    val receivedAt: Instant?,
)

data class BboxVehiclePositionDto(
    val providerId: String,
    val feedId: String,
    val entityId: String,
    val tripId: String?,
    val routeId: String?,
    val vehicleId: String?,
    val vehicleLabel: String?,
    val lat: Double,
    val lon: Double,
    val bearing: Float?,
    val currentStopSequence: Int?,
    val stopId: String?,
    val currentStatus: String?,
    val freshness: String,
    val sourceTimestamp: Instant?,
    /** Published route short name when the schedule match is unique. Null otherwise. */
    val routeShortName: String? = null,
    /** Published route long name when the schedule match exists. Blank or missing stays null. */
    val routeLongName: String? = null,
    /** Stable mode from the published route type. Null when unknown or unmatched. */
    val mode: String? = null,
    /** Published trip headsign. Null when the trip is unmatched or the headsign is blank. */
    val headsign: String? = null,
    /** Agency timezone from the matched schedule. Null when unmatched. */
    val timeZone: String? = null,
    /** Data origin of the GPS observation. */
    val provenance: String? = null,
    /** Published GTFS route_color when the schedule match exists. Blank or invalid stays null. */
    val color: String? = null,
    /** Published GTFS route_text_color when the schedule match exists. Blank or invalid stays null. */
    val textColor: String? = null,
    /** Published GTFS trip short name when the trip match exists. Blank or missing stays null. */
    val tripShortName: String? = null,
    /** Published agency name when the schedule match exists. Blank or missing stays null. */
    val agencyName: String? = null,
    /** Published agency URL when the schedule match exists and the URL is http or https. Blank, missing, and other schemes stay null. */
    val agencyUrl: String? = null,
    /** Published GTFS agency_lang when the schedule match exists. Blank, missing, or whitespace stays null. */
    val agencyLang: String? = null,
)

data class BboxVehiclePositionsResponse(
    val bbox: String,
    val freshness: String,
    val vehicles: List<BboxVehiclePositionDto>,
    val feeds: List<RealtimeFeedSummary>,
    val truncated: Boolean = false, // pragma: allowlist secret
    val notes: List<String>,
)

data class DisruptionAlertDto(
    val providerId: String,
    val feedId: String,
    val entityId: String,
    val cause: String?,
    val effect: String?,
    val headerText: String?,
    val descriptionText: String?,
    val routeIds: List<String>,
    val stopIds: List<String>,
    val activeStart: Instant?,
    val activeEnd: Instant?,
    val freshness: String,
    val sourceTimestamp: Instant? = null,
    val receivedAt: Instant? = null,
    /** Data origin of the alert observation. */
    val provenance: String? = null,
    val informedRoutes: List<AlertInformedRoute> = emptyList(),
    val informedStops: List<AlertInformedStop> = emptyList(),
)

data class DisruptionsResponse(
    val freshness: String,
    val alerts: List<DisruptionAlertDto>,
    val feeds: List<RealtimeFeedSummary>,
    val truncated: Boolean = false, // pragma: allowlist secret
    val notes: List<String>,
)

fun ParsedRtFeed.toHistorySamples(): List<PublicVehicleHistorySample> {
    if (vehicles.isEmpty()) return emptyList()
    return vehicles.map { v ->
        PublicVehicleHistorySample(
            providerId = providerId,
            feedId = feedId,
            entityId = v.entityId,
            vehicleId = v.vehicleId,
            vehicleLabel = v.vehicleLabel,
            tripExternalId = v.tripExternalId,
            routeExternalId = v.routeExternalId,
            // Preserve null GPS — never invent coordinates.
            latitude = v.position?.latitude,
            longitude = v.position?.longitude,
            bearing = v.bearing,
            freshness = freshness.name,
            sourceTimestamp = v.entityTimestamp ?: headerTimestamp,
            receivedAt = receivedAt,
        )
    }
}

/** Informed route on a service alert. Published schedule fields stay null when the route is unmatched. */
data class AlertInformedRoute(
    val id: String,
    val shortName: String? = null,
    val longName: String? = null,
    val mode: String? = null,
    val color: String? = null,
    val textColor: String? = null,
    /** Published agency name for this route. Blank or missing stays null. */
    val agencyName: String? = null,
    /** Published agency URL when it is http or https. Blank, missing, and other schemes stay null. */
    val agencyUrl: String? = null,
    /** Published GTFS agency_lang. Blank, missing, or a value with whitespace stays null. */
    val agencyLang: String? = null,
    /** Published GTFS route_id. Blank or unmatched stays null. */
    val externalId: String? = null,
)

/** Informed stop on a service alert. A published name stays null when the stop is unmatched. */
data class AlertInformedStop(
    val id: String,
    val name: String? = null,
    val stopCode: String? = null,
    /** Published Irish stop_name translation. Missing or identical to the published name stays null. */
    val translatedStopName: String? = null,
    /** Published GTFS stop_id. Blank or unmatched stays null. */
    val externalId: String? = null,
)
