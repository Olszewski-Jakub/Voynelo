package com.sethlen.voynelo.ingestion // pragma: allowlist secret

import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class NearbyStopsResponse(
    val lat: Double,
    val lon: Double,
    val radiusM: Int,
    val stops: List<NearbyStop>,
)

data class NearbyStop(
    val id: String,
    val externalId: String,
    val name: String,
    val lat: Double?,
    val lon: Double?,
    val distanceM: Double,
    val providerId: String,
    val feedId: String,
    /** Published GTFS platform_code. Null when the snapshot omits it. */
    val platformCode: String? = null,
    /** Published GTFS stop_code. Null when the snapshot omits it. */
    val stopCode: String? = null,
    /** Published Irish stop_name translation. Missing or identical to name stays null. */
    val translatedStopName: String? = null,
    /** Agency timezone used to interpret the next departure. */
    val timeZone: String? = null,
    /** Published snapshot id. Missing stays null. */
    val snapshotId: String? = null,
    /**
     * Next remaining departure at this stop for the current agency service date.
     * Null when none remain or the board could not be read. Never invented.
     */
    val nextDeparture: NearbyNextDeparture? = null,
)

data class NearbyNextDeparture(
    val tripId: String,
    val routeId: String,
    val routeShortName: String?,
    val routeLongName: String?,
    val headsign: String?,
    /** GTFS wall-clock time; may be beyond 24:00. */
    val departureTime: String,
    val departureTimeSeconds: Int,
    val freshness: String,
    /** ISO local date in [timeZone]. */
    val serviceDate: String,
    val timeZone: String,
    /** Whole minutes until departure at response time; 0 means due. */
    val minutesUntil: Int,
    val delaySeconds: Int? = null,
    val provenance: String? = null,
    /** Planned schedule instant in UTC. Null only when the board could not interpret the time. */
    val plannedDepartureAt: Instant? = null,
    /** Official estimated instant when a trusted delay applies. Null when no estimate exists. */
    val estimatedDepartureAt: Instant? = null,
    /** Stable mode derived from published GTFS route_type. Null when the type is unknown. */
    val mode: String? = null,
    /** Observation time copied from the merged departure. Null for schedule-only rows. */
    val sourceTimestamp: Instant? = null,
    val receivedAt: Instant? = null,
    /** Published platform of the boarded stop. Blank or missing stays null. */
    val platformCode: String? = null,
    /** Published GTFS route_color. Blank or invalid stays null. */
    val color: String? = null,
    /** Published GTFS route_text_color. Blank or invalid stays null. */
    val textColor: String? = null,
    /** Published agency name for this departure's route. Blank or missing stays null. */
    val agencyName: String? = null,
    /** Published agency URL when it is http or https. Blank, missing, and other schemes stay null. */
    val agencyUrl: String? = null,
    /** Published GTFS agency_lang. Blank, missing, or a value with whitespace stays null. */
    val agencyLang: String? = null,
    /** Published GTFS trip short name. Blank or missing stays null. */
    val tripShortName: String? = null,
    /** Published GTFS pickup_type 0-3. Missing or unknown stays null. Type 1 is omitted from departure lists. */
    val pickupType: Int? = null,
    /** Published GTFS drop_off_type 0-3 for the boarded stop. Missing or unknown stays null. */
    val dropOffType: Int? = null,
    /** Published stop headsign for the boarded stop. Blank or missing stays null. */
    val stopHeadsign: String? = null,
    /** Published GTFS direction of the trip. Null when the trip omits it. */
    val directionId: Int? = null,
    /** Published GTFS block_id. Blank or missing stays null. */
    val blockId: String? = null,
    /** Published GTFS timepoint 0 or 1 for the boarded stop. Missing or unknown stays null. */
    val timepoint: Int? = null,
    /** Published GTFS wheelchair_accessible 1 or 2. Blank, 0, and unknown stay null. */
    val wheelchairAccessible: Int? = null,
    /** Published GTFS bikes_allowed 1 or 2. Blank, 0, and unknown stay null. */
    val bikesAllowed: Int? = null,
    /** Published GTFS calendar_dates exception 1 or 2 for this service date. Missing stays null. */
    val serviceException: Int? = null,
    /** Published calendar weekdays. A missing calendar row stays null. */
    val serviceDays: List<String>? = null,
    val serviceStartDate: String? = null,
    val serviceEndDate: String? = null,
    /** Published calendar_dates type 1 dates. Missing stays null. */
    val addedServiceDates: List<String>? = null,
    /** Published calendar_dates type 2 dates. Missing stays null. */
    val removedServiceDates: List<String>? = null,
    /** True when more stored exception dates exist past the published cap. */
    val serviceExceptionsTruncated: Boolean = false, // pragma: allowlist secret
    /** Published GTFS arrival time at the boarded stop. Blank stays null. */
    val arrivalTime: String? = null,
    val arrivalTimeSeconds: Int? = null,
)

data class StopDetailResponse(
    val id: String,
    val externalId: String,
    val name: String,
    val stopCode: String?,
    val platformCode: String?,
    val description: String?,
    val lat: Double?,
    val lon: Double?,
    val locationType: Int,
    val parentStation: String?,
    val providerId: String,
    val feedId: String,
    /** Agreed serving-agency timezone. Null when serving agencies disagree or none is published. */
    val timeZone: String?,
    /** Published Irish stop_name translation. Missing or identical to name stays null. */
    val translatedStopName: String? = null,
    /** Published snapshot that supplied this stop. */
    val snapshotId: String? = null,
    /** Published routes that call at this stop. Empty when none are published. */
    val routes: List<StopRouteHit> = emptyList(),
    val routesTruncated: Boolean = false, // pragma: allowlist secret
)

data class StopRouteHit(
    val id: String,
    /** Published GTFS route_id. Blank stays null. */
    val externalId: String? = null,
    val shortName: String?,
    val longName: String?,
    val routeType: Int,
    /** Stable mode derived from published GTFS route_type. Null when the type is unknown. */
    val mode: String? = null,
    /** Agency timezone from the published snapshot. */
    val timeZone: String? = null,
    /** Published GTFS route_color. Blank or invalid stays null. */
    val color: String? = null,
    /** Published GTFS route_text_color. Blank or invalid stays null. */
    val textColor: String? = null,
    /** Published agency name for this route. Blank or missing stays null. */
    val agencyName: String? = null,
    /** Published agency URL when it is http or https. Blank, missing, and other schemes stay null. */
    val agencyUrl: String? = null,
    /** Published GTFS agency_lang. Blank, missing, or a value with whitespace stays null. */
    val agencyLang: String? = null,
    /** Published provider that supplied this serving route. Blank stays null. */
    val providerId: String? = null,
    /** Published feed that supplied this serving route. Blank stays null. */
    val feedId: String? = null,
)

data class SearchResponse(
    val query: String,
    val stops: List<SearchStopHit>,
    val routes: List<SearchRouteHit>,
    /** True when more published stops matched than the requested limit. */
    val stopsTruncated: Boolean = false, // pragma: allowlist secret
    /** True when more published routes matched than the requested limit. */
    val routesTruncated: Boolean = false, // pragma: allowlist secret
)

data class SearchStopHit(
    val id: String,
    val name: String,
    val lat: Double?,
    val lon: Double?,
    val providerId: String,
    val feedId: String,
    /** Published GTFS stop_id. Blank stays null. */
    val externalId: String? = null,
    /** Published platform code for this stop. Blank or missing stays null. */
    val platformCode: String? = null,
    /** Published GTFS stop_code. Null when the snapshot omits it. */
    val stopCode: String? = null,
    /** Agency timezone from the published snapshot. */
    val timeZone: String? = null,
    /** Published Irish stop_name translation. Missing or identical to name stays null. */
    val translatedStopName: String? = null,
    /** Published snapshot id. Missing stays null. */
    val snapshotId: String? = null,
)

data class SearchRouteHit(
    val id: String,
    val shortName: String?,
    val longName: String?,
    val routeType: Int,
    val providerId: String,
    val feedId: String,
    /** Published GTFS route_id. Blank stays null. */
    val externalId: String? = null,
    /** Stable mode derived from published GTFS route_type. Null when the type is unknown. */
    val mode: String? = null,
    /** Agency timezone from the published snapshot. */
    val timeZone: String? = null,
    /** Published GTFS route_color. Blank or invalid stays null. */
    val color: String? = null,
    /** Published GTFS route_text_color. Blank or invalid stays null. */
    val textColor: String? = null,
    /** Published agency name for this route. Blank or missing stays null. */
    val agencyName: String? = null,
    /** Published agency URL when it is http or https. Blank, missing, and other schemes stay null. */
    val agencyUrl: String? = null,
    /** Published GTFS agency_lang. Blank, missing, or a value with whitespace stays null. */
    val agencyLang: String? = null,
    /** Published snapshot id. Missing stays null. */
    val snapshotId: String? = null,
)

data class RouteDetailResponse(
    val id: String,
    val externalId: String,
    val shortName: String?,
    val longName: String?,
    val description: String?,
    val routeType: Int,
    /** Stable mode derived from published GTFS route_type. Null when the type is unknown. */
    val mode: String? = null,
    val color: String?,
    val textColor: String?,
    val agencyId: String?,
    /** Published agency name. Blank or missing stays null. */
    val agencyName: String? = null,
    /** Published agency URL when it is http or https. Blank, missing, and other schemes stay null. */
    val agencyUrl: String? = null,
    /** Published GTFS agency_lang. Blank, missing, or a value with whitespace stays null. */
    val agencyLang: String? = null,
    val providerId: String,
    val feedId: String,
    val snapshotId: UUID,
    /** Agency service date used to choose representative trips. */
    val serviceDate: LocalDate? = null,
    val timeZone: String? = null,
    /** Representative published trip patterns for this route. Empty when the snapshot has no trips. */
    val directions: List<RouteDirection> = emptyList(),
    val directionsTruncated: Boolean = false, // pragma: allowlist secret
)

data class RouteDirection(
    val directionId: Int?,
    val headsign: String?,
    val tripId: String,
    val canonicalTripId: String,
    val shapeId: String?,
    /** True when the representative trip runs on the route service date. */
    val operatesOnServiceDate: Boolean? = null,
    val stops: List<RouteStopCall>,
    val stopsTruncated: Boolean = false, // pragma: allowlist secret
    /** Published GTFS shape points only. Empty when the trip has no shape. */
    val shape: List<RouteShapePoint>,
    val shapeTruncated: Boolean = false, // pragma: allowlist secret
    /** SCHEDULED, LIVE_OPERATOR, CANCELLED, or STALE after trip-update merge. */
    val freshness: String = "SCHEDULED",
    val provenance: String = "gtfs-schedule",
    val sourceTimestamp: Instant? = null,
    val receivedAt: Instant? = null,
    val realtimeApplied: Boolean = false, // pragma: allowlist secret
    val realtimeStaleRejected: Boolean = false, // pragma: allowlist secret
    /** Published GTFS trip short name of the representative trip. Blank or missing stays null. */
    val tripShortName: String? = null,
    /** Published GTFS block_id of the representative trip. Blank or missing stays null. */
    val blockId: String? = null,
    /** Published GTFS wheelchair_accessible 1 or 2. Blank, 0, and unknown stay null. */
    val wheelchairAccessible: Int? = null,
    /** Published GTFS bikes_allowed 1 or 2. Blank, 0, and unknown stay null. */
    val bikesAllowed: Int? = null,
    /** Published GTFS calendar_dates exception 1 or 2 for this service date. Missing stays null. */
    val serviceException: Int? = null,
    /** Published calendar weekdays that are set. Missing calendar row or no set day stays null. */
    val serviceDays: List<String>? = null,
    /** Published calendar start date. Missing calendar row stays null. */
    val serviceStartDate: String? = null,
    /** Published calendar end date. Missing calendar row stays null. */
    val serviceEndDate: String? = null,
    /** Published calendar_dates type 1 dates. Missing stays null. */
    val addedServiceDates: List<String>? = null,
    /** Published calendar_dates type 2 dates. Missing stays null. */
    val removedServiceDates: List<String>? = null,
    /** True when more stored exception dates exist past the published cap. */
    val serviceExceptionsTruncated: Boolean = false, // pragma: allowlist secret
)

data class TripDetailResponse(
    val id: String,
    val externalId: String,
    val routeId: String,
    val routeShortName: String?,
    val routeLongName: String?,
    val headsign: String?,
    val tripShortName: String?,
    val directionId: Int?,
    val serviceId: String,
    val shapeId: String?,
    val providerId: String,
    val feedId: String,
    val snapshotId: UUID,
    val timeZone: String,
    /** Service date used to interpret stop-time ISO instants. */
    val serviceDate: LocalDate? = null,
    /** True when the published calendar runs this trip on [serviceDate]. */
    val operatesOnServiceDate: Boolean? = null,
    val routeType: Int? = null,
    /** Stable mode derived from published GTFS route_type. Null when the type is unknown. */
    val mode: String? = null,
    /** SCHEDULED, LIVE_OPERATOR, CANCELLED, or STALE after trip-update merge. */
    val freshness: String = "SCHEDULED",
    val provenance: String = "gtfs-schedule",
    val sourceTimestamp: Instant? = null,
    val receivedAt: Instant? = null,
    val realtimeApplied: Boolean = false, // pragma: allowlist secret
    val realtimeStaleRejected: Boolean = false, // pragma: allowlist secret
    val stopTimes: List<TripStopTime>,
    /** Published GTFS route_id for this trip's route. Blank stays null. */
    val routeExternalId: String? = null,
    /** Published GTFS route_color for this trip's route. Blank or invalid stays null. */
    val color: String? = null,
    /** Published GTFS route_text_color for this trip's route. Blank or invalid stays null. */
    val textColor: String? = null,
    /** Published route agency id. Null when the snapshot omits it. */
    val agencyId: String? = null,
    /** Published agency name for this trip's route. Blank or missing stays null. */
    val agencyName: String? = null,
    /** Published agency URL when it is http or https. Blank, missing, and other schemes stay null. */
    val agencyUrl: String? = null,
    /** Published GTFS agency_lang. Blank, missing, or a value with whitespace stays null. */
    val agencyLang: String? = null,
    val stopTimesTruncated: Boolean = false, // pragma: allowlist secret
    /** Published GTFS block_id. Blank or missing stays null. */
    val blockId: String? = null,
    /** Published GTFS wheelchair_accessible 1 or 2. Blank, 0, and unknown stay null. */
    val wheelchairAccessible: Int? = null,
    /** Published GTFS bikes_allowed 1 or 2. Blank, 0, and unknown stay null. */
    val bikesAllowed: Int? = null,
    /** Published GTFS calendar_dates exception 1 or 2 for this service date. Missing stays null. */
    val serviceException: Int? = null,
    /** Published calendar weekdays that are set. Missing calendar row or no set day stays null. */
    val serviceDays: List<String>? = null,
    /** Published calendar start date. Missing calendar row stays null. */
    val serviceStartDate: String? = null,
    /** Published calendar end date. Missing calendar row stays null. */
    val serviceEndDate: String? = null,
    /** Published calendar_dates type 1 dates. Missing stays null. */
    val addedServiceDates: List<String>? = null,
    /** Published calendar_dates type 2 dates. Missing stays null. */
    val removedServiceDates: List<String>? = null,
    /** True when more stored exception dates exist past the published cap. */
    val serviceExceptionsTruncated: Boolean = false, // pragma: allowlist secret
    /** Published GTFS shape points only. Empty when the trip has no shape. */
    val shape: List<RouteShapePoint>,
    val shapeTruncated: Boolean = false, // pragma: allowlist secret
)

data class TripStopTime(
    val id: String,
    val externalId: String,
    val name: String,
    val lat: Double?,
    val lon: Double?,
    val stopSequence: Int,
    val arrivalTime: String?,
    val arrivalTimeSeconds: Int?,
    val departureTime: String?,
    val departureTimeSeconds: Int?,
    /** Planned arrival instant. Null when the published arrival time is missing. */
    val plannedArrivalAt: Instant? = null,
    /** Planned departure instant. Null when the published departure time is missing. */
    val plannedDepartureAt: Instant? = null,
    /** Official delay in seconds when a fresh trip update applies. Null otherwise. */
    val delaySeconds: Int? = null,
    val freshness: String = "SCHEDULED",
    val provenance: String = "gtfs-schedule",
    /** Estimated arrival from published time plus official delay. Null without delay evidence. */
    val estimatedArrivalAt: Instant? = null,
    /** Estimated departure from published time plus official delay. Null without delay evidence. */
    val estimatedDepartureAt: Instant? = null,
    /** Published platform code for this stop. Blank or missing stays null. */
    val platformCode: String? = null,
    /** Published GTFS stop_code. Blank or missing stays null. */
    val stopCode: String? = null,
    /** Agency timezone used to interpret the published stop clocks. */
    val timeZone: String? = null,
    /** Observation time of the applied trip update. Null when this stop stayed schedule-only. */
    val sourceTimestamp: Instant? = null,
    /** Receipt time of the trip-update feed when this stop was updated. Null when schedule-only. */
    val receivedAt: Instant? = null,
    /** Published GTFS stop_headsign. Blank or missing stays null. */
    val stopHeadsign: String? = null,
    /** Published GTFS pickup_type 0-3. Missing or unknown stays null. */
    val pickupType: Int? = null,
    /** Published GTFS drop_off_type 0-3. Missing or unknown stays null. */
    val dropOffType: Int? = null,
    /** Published GTFS timepoint 0 or 1. Missing or unknown stays null. Blank stays null. */
    val timepoint: Int? = null,
    /** Published Irish stop_name translation. Missing or identical to name stays null. */
    val translatedStopName: String? = null,
)

data class RouteStopCall(
    val id: String,
    val externalId: String,
    val name: String,
    val lat: Double?,
    val lon: Double?,
    val stopSequence: Int,
    /** Published platform code for this stop. Blank or missing stays null. */
    val platformCode: String? = null,
    /** Published GTFS stop_code. Blank or missing stays null. */
    val stopCode: String? = null,
    /** Published GTFS arrival clock. May be beyond 24:00. Null when the snapshot omits it. */
    val arrivalTime: String? = null,
    val arrivalTimeSeconds: Int? = null,
    /** Published GTFS departure clock. May be beyond 24:00. Null when the snapshot omits it. */
    val departureTime: String? = null,
    val departureTimeSeconds: Int? = null,
    /** Planned arrival instant in UTC. Null when no published arrival seconds exist. */
    val plannedArrivalAt: Instant? = null,
    /** Planned departure instant in UTC. Null when no published departure seconds exist. */
    val plannedDepartureAt: Instant? = null,
    /** Agency timezone used to interpret the published stop clocks. */
    val timeZone: String? = null,
    /** Official delay in seconds when a fresh trip update applies. Null otherwise. */
    val delaySeconds: Int? = null,
    val freshness: String = "SCHEDULED",
    val provenance: String = "gtfs-schedule",
    /** Estimated arrival from published time plus official delay. Null without delay evidence. */
    val estimatedArrivalAt: Instant? = null,
    /** Estimated departure from published time plus official delay. Null without delay evidence. */
    val estimatedDepartureAt: Instant? = null,
    /** Observation time of the applied trip update. Null when this stop stayed schedule-only. */
    val sourceTimestamp: Instant? = null,
    /** Receipt time of the trip-update feed when this stop was updated. Null when schedule-only. */
    val receivedAt: Instant? = null,
    /** Published GTFS stop_headsign. Blank or missing stays null. */
    val stopHeadsign: String? = null,
    /** Published GTFS pickup_type 0-3. Missing or unknown stays null. */
    val pickupType: Int? = null,
    /** Published GTFS drop_off_type 0-3. Missing or unknown stays null. */
    val dropOffType: Int? = null,
    /** Published GTFS timepoint 0 or 1. Missing or unknown stays null. Blank stays null. */
    val timepoint: Int? = null,
    /** Published Irish stop_name translation. Missing or identical to name stays null. */
    val translatedStopName: String? = null,
)

data class RouteShapePoint(
    val lat: Double,
    val lon: Double,
    val sequence: Int,
    /** Published GTFS shape_dist_traveled. Missing, negative, or non-finite stays null. Units are whatever the feed published. */
    val shapeDistTraveled: Double? = null,
)

data class StopDeparturesResponse(
    val stopId: String,
    val stopName: String,
    val serviceDate: LocalDate,
    /** Agreed serving-agency timezone. Null when serving agencies disagree or none is published. */
    val timeZone: String?,
    val freshness: String,
    val departures: List<ScheduledDeparture>,
    /** Published platform code for this stop. Blank or missing stays null. */
    val platformCode: String? = null,
    /** Published GTFS stop_code. Blank or missing stays null. */
    val stopCode: String? = null,
    /** Published Irish stop_name translation. Missing or identical to the published name stays null. */
    val translatedStopName: String? = null,
    /** Published GTFS stop_id. Blank stays null. */
    val externalId: String? = null,
    /** Published snapshot that supplied this board. */
    val snapshotId: String? = null,
    /** Published provider id for this board. Blank stays null. */
    val providerId: String? = null,
    /** Published feed id for this board. Blank stays null. */
    val feedId: String? = null,
    /** GTFS-RT feed header timestamp when trip updates were applied; null for schedule-only. */
    val sourceTimestamp: Instant? = null,
    /** When the RT feed was read from disk / received. */
    val receivedAt: Instant? = null,
    /** True when at least one LIVE_OPERATOR trip update was merged. */
    val realtimeApplied: Boolean = false, // pragma: allowlist secret
    /** True when RT was present but rejected as STALE (schedule fallback kept). */
    val realtimeStaleRejected: Boolean = false, // pragma: allowlist secret
)

data class ScheduledDeparture(
    val tripId: String,
    val routeId: String,
    val routeShortName: String?,
    val routeLongName: String?,
    val headsign: String?,
    val departureTime: String,
    val departureTimeSeconds: Int,
    val arrivalTime: String?,
    val arrivalTimeSeconds: Int?,
    val stopSequence: Int,
    val serviceId: String,
    val freshness: String = "SCHEDULED",
    /** Official GTFS-RT delay in seconds when applied; null for schedule-only rows. */
    val delaySeconds: Int? = null,
    /** Original schedule departure before RT delay (set when delay applied). */
    val scheduledDepartureTime: String? = null,
    val scheduledDepartureTimeSeconds: Int? = null,
    val sourceTimestamp: Instant? = null,
    val receivedAt: Instant? = null,
    /** `gtfs-schedule` or `gtfs-rt-trip-update`. */
    val provenance: String? = "gtfs-schedule",
    /** Planned schedule instant. GTFS hours beyond 24:00 roll to the next local day. */
    val plannedDepartureAt: Instant? = null,
    /**
     * Official estimated instant when a trusted delay is applied.
     * Null for schedule-only, cancelled, or delay-free live rows. Never invented.
     */
    val estimatedDepartureAt: Instant? = null,
    /** Stable mode derived from published GTFS route_type. Null when the type is unknown. */
    val mode: String? = null,
    /**
     * GTFS service date for this row. Overnight times beyond 24:00 stay on this date
     * even when the board itself is labelled with the following local day.
     */
    val serviceDate: LocalDate? = null,
    /** First or boarded stop canonical id. Null on older stop-board rows. */
    val stopId: String? = null,
    val stopName: String? = null,
    /** Published platform code for the boarded stop. Blank or missing stays null. */
    val platformCode: String? = null,
    /** Published GTFS stop_code for the boarded stop. Blank or missing stays null. */
    val stopCode: String? = null,
    /** Agency timezone used to interpret this departure clock. Blank stays null. */
    val timeZone: String? = null,
    /** Published GTFS route_color. Blank or invalid stays null. */
    val color: String? = null,
    /** Published GTFS route_text_color. Blank or invalid stays null. */
    val textColor: String? = null,
    /** Published agency name for this departure's route. Blank or missing stays null. */
    val agencyName: String? = null,
    /** Published agency URL when it is http or https. Blank, missing, and other schemes stay null. */
    val agencyUrl: String? = null,
    /** Published GTFS agency_lang. Blank, missing, or a value with whitespace stays null. */
    val agencyLang: String? = null,
    /** Published GTFS trip short name. Blank or missing stays null. */
    val tripShortName: String? = null,
    /** Published GTFS pickup_type 0-3. Missing or unknown stays null. Type 1 is omitted from departure lists. */
    val pickupType: Int? = null,
    /** Published GTFS drop_off_type 0-3 for the boarded stop. Missing or unknown stays null. */
    val dropOffType: Int? = null,
    /** Published stop headsign for the boarded stop. Blank or missing stays null. */
    val stopHeadsign: String? = null,
    /** Published GTFS direction of the trip. Null when the trip omits it. */
    val directionId: Int? = null,
    /** Published GTFS block_id. Blank or missing stays null. */
    val blockId: String? = null,
    /** Published GTFS timepoint 0 or 1 for the boarded stop. Missing or unknown stays null. */
    val timepoint: Int? = null,
    /** Published GTFS wheelchair_accessible 1 or 2. Blank, 0, and unknown stay null. */
    val wheelchairAccessible: Int? = null,
    /** Published GTFS bikes_allowed 1 or 2. Blank, 0, and unknown stay null. */
    val bikesAllowed: Int? = null,
    /** Published Irish stop_name translation for the boarded stop. Missing or identical stays null. */
    val translatedStopName: String? = null,
    /** Published GTFS calendar_dates exception 1 or 2 for this row's service date. Missing stays null. */
    val serviceException: Int? = null,
    /** Published calendar weekdays for this trip's service. A missing calendar row stays null. */
    val serviceDays: List<String>? = null,
    /** Published calendar start date as ISO. Null when the snapshot has no calendar row. */
    val serviceStartDate: String? = null,
    /** Published calendar end date as ISO. Null when the snapshot has no calendar row. */
    val serviceEndDate: String? = null,
    /** Published calendar_dates type 1 dates. Missing stays null. */
    val addedServiceDates: List<String>? = null,
    /** Published calendar_dates type 2 dates. Missing stays null. */
    val removedServiceDates: List<String>? = null,
    /** True when more stored exception dates exist past the published cap. */
    val serviceExceptionsTruncated: Boolean = false, // pragma: allowlist secret
)

data class RouteDeparturesResponse(
    val routeId: String,
    val routeShortName: String?,
    val routeLongName: String?,
    val serviceDate: LocalDate,
    val timeZone: String,
    val freshness: String,
    val departures: List<ScheduledDeparture>,
    val sourceTimestamp: Instant? = null,
    val receivedAt: Instant? = null,
    /** Published GTFS route_id. Blank stays null. */
    val externalId: String? = null,
    /** Published snapshot that supplied this timetable. */
    val snapshotId: String? = null,
    /** Published provider id for this timetable. Blank stays null. */
    val providerId: String? = null,
    /** Published feed id for this timetable. Blank stays null. */
    val feedId: String? = null,
    val realtimeApplied: Boolean = false, // pragma: allowlist secret
    val realtimeStaleRejected: Boolean = false, // pragma: allowlist secret
)

/** Published route identity for an informed alert route. Missing schedule fields stay null. */
data class PublishedRouteIdentity(
    val id: String,
    val shortName: String?,
    val longName: String?,
    val mode: String?,
    val color: String?,
    val textColor: String?,
    /** Published agency name for this route. Blank or missing stays null. */
    val agencyName: String? = null,
    /** Published agency URL when it is http or https. Blank, missing, and other schemes stay null. */
    val agencyUrl: String? = null,
    /** Published GTFS agency_lang. Blank, missing, or a value with whitespace stays null. */
    val agencyLang: String? = null,
    /** Published GTFS route_id. Blank stays null. */
    val externalId: String? = null,
)

/** Published stop identity for an informed alert stop. A missing name or stop code stays null. */
data class PublishedStopIdentity(
    val id: String,
    val name: String?,
    val stopCode: String? = null,
    /** Published Irish stop_name translation. Missing or identical to the published name stays null. */
    val translatedStopName: String? = null,
    /** Published GTFS stop_id. Blank or missing stays null. */
    val externalId: String? = null,
)
