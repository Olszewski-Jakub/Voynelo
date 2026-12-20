package com.sethlen.voynelo.api.v1 // pragma: allowlist secret

import com.sethlen.voynelo.ingestion.ScheduleQueryService // pragma: allowlist secret
import com.sethlen.voynelo.routing.JourneyItinerary // pragma: allowlist secret
import com.sethlen.voynelo.routing.JourneyLeg // pragma: allowlist secret
import com.sethlen.voynelo.routing.JourneyPlanRequest // pragma: allowlist secret
import com.sethlen.voynelo.routing.JourneyPlanResult // pragma: allowlist secret
import com.sethlen.voynelo.api.ops.JourneyPlanMetrics // pragma: allowlist secret
import com.sethlen.voynelo.realtime.JourneyLegObservationService // pragma: allowlist secret
import com.sethlen.voynelo.routing.RoutingEngine // pragma: allowlist secret
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import jakarta.validation.constraints.DecimalMax
import jakarta.validation.constraints.DecimalMin
import jakarta.validation.constraints.NotNull
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.time.Instant

@RestController
@RequestMapping("/v1")
@Tag(name = "Journeys")
class JourneyController(
    private val routingEngine: RoutingEngine,
    private val journeyPlanMetrics: JourneyPlanMetrics,
    private val scheduleQueryService: ScheduleQueryService,
    private val journeyLegObservationService: JourneyLegObservationService,
) {
    @PostMapping("/journeys/plan")
    @Operation(
        summary = "Plan a journey via OpenTripPlanner",
        description =
            "Returns real OTP itinerary legs when the routing engine is enabled and reachable. " +
                "Never fabricates itineraries: empty OTP results become NO_ROUTE; disabled/down OTP becomes UNAVAILABLE. " +
                "Legs include OTP trip gtfsIds when OTP returns them. A published schedule match adds canonicalTripId. " +
                "Legs include OTP walking and transit geometry when OTP returns an encoded polyline. Missing geometry stays empty. " +
                "A matched published trip also carries the trip-detail freshness, service date, official delay, and estimated times. " +
                "Boarding and alighting platforms come from the matched published stop times. Missing platform stays null. " +
                "Boarding and alighting stop codes come from the matched published stop times. Missing stop code stays null. " +
                "Boarding and alighting Irish stop names come from the matched published stop times when the translation differs from the published name. Missing or identical translations stay null. Walk legs leave these names absent. " +
                "A matched published trip also carries its headsign and data-origin token. Missing values stay null. " +
                "A matched published trip also carries its published GTFS trip short name. Missing name stays null. " +
                "A matched published trip also carries its published direction when the trip has one. " +
                "Boarding and alighting pickup and drop-off types come from the matched published stop times when the value is 0 to 3. Missing or unknown stays null. Boarding and alighting stop headsigns come from the matched published stop times. Blank or missing stays null. The API does not invent a stop headsign from the trip headsign. Boarding and alighting arrival and departure clocks come from the matched published stop times. Blank or missing stays null. The API does not invent an arrival from the departure. GTFS hours beyond 24:00 stay on the service date. Boarding and alighting planned arrival and departure instants come from the matched published stop times as ISO timestamps. A missing instant stays null. The API does not copy the routing-engine leg time into these fields. A matched published trip also returns the published stops strictly between the boarding and alighting stop sequences as intermediateStops. An empty list stays null. The API publishes at most 40 intermediate stops and sets intermediateStopsTruncated when more exist. Walk legs and unmatched stops leave the list absent. The API does not invent intermediate stops from geometry. Each intermediate stop also carries the official delay, freshness, and estimated arrival and departure instants when the trip-update merge has that evidence. Missing estimates stay null. The API does not invent an estimate from the schedule. Each intermediate stop also carries the published stop code, pickup and drop-off types, timepoint, and planned arrival and departure instants when those values are present. A blank stop code, a pickup or drop-off outside 0 to 3, a timepoint other than 0 or 1, and a missing planned instant stay null. Boarding, alighting, and intermediate stops also carry published schedule latitude and longitude when both values are finite and inside the geographic range. A missing or invalid coordinate stays null. The API does not copy routing-engine geometry endpoints into these fields. Matched boarding and alighting stops also carry the canonical schedule stop id. Walk legs and unmatched stops leave those ids absent. Each intermediate stop also carries provenance and observation timestamps from the trip-detail merge. A blank provenance or a missing timestamp stays null. A matched published trip also carries the canonical schedule route id as canonicalRouteId. The OTP route id stays unchanged. Walk legs and unmatched trips leave the canonical route id absent. A matched published trip also carries the published GTFS route_id as routeExternalId, plus the published provider id and feed id. A blank value stays null. Walk legs and unmatched trips leave those fields absent. " +
                "A matched published trip also carries its published GTFS block_id. Blank or missing stays null. " +
                "Boarding and alighting timepoints come from the matched published stop times when the value is 0 or 1. Blank, missing, or unknown stays null. " +
                "A matched published trip also carries wheelchair_accessible and bikes_allowed when the value is 1 or 2. Blank, 0, and unknown stay null. A matched published trip also carries published GTFS calendar_dates exception_type 1 or 2 for the leg service date. A missing exception stays null. A matched published trip also carries published calendar weekdays and start and end dates when the snapshot has a calendar row. A missing calendar row stays null. A matched published trip also carries stored calendar_dates type 1 dates as addedServiceDates and type 2 dates as removedServiceDates. A missing list stays null. The API publishes at most 40 stored exception dates and sets serviceExceptionsTruncated when more exist. Walk legs leave these fields absent. The API does not invent weekdays or exception dates from the weekday calendar. " +
                "A matched published trip also carries its agency timezone. Missing values stay null. " +
                "A matched published trip also carries the agency URL when it is http or https. Blank, missing, and other schemes stay null. A matched published trip also carries published GTFS agency_lang when the stored value is nonblank and has no whitespace. Missing stays null. The API does not invent a language from feed_info. " +
                "A matched published trip also carries the published route colour when it is six hex digits. Blank or invalid colour stays null. " +
                "Cancelled trips stay visible and are marked CANCELLED. Missing updates stay schedule-only.",
    )
    fun plan(
        @Valid @RequestBody body: JourneyPlanHttpRequest,
    ): ResponseEntity<JourneyPlanHttpResponse> {
        if (body.departAt != null && body.arriveBy != null) {
            throw IllegalArgumentException("Provide at most one of departAt or arriveBy")
        }

        val result =
            routingEngine.plan(
                JourneyPlanRequest(
                    fromLat = body.fromLat,
                    fromLon = body.fromLon,
                    toLat = body.toLat,
                    toLon = body.toLon,
                    departAt = body.departAt,
                    arriveBy = body.arriveBy,
                ),
            )
        journeyPlanMetrics.record(result)

        return when (result) {
            is JourneyPlanResult.Itineraries ->
                ResponseEntity.ok(
                    JourneyPlanHttpResponse(
                        status = "ITINERARIES",
                        itineraries = result.itineraries.map { it.toHttp(body.arriveBy?.toString()) },
                    ),
                )
            is JourneyPlanResult.NoRoute ->
                ResponseEntity.ok(
                    JourneyPlanHttpResponse(
                        status = "NO_ROUTE",
                        reason = result.reason,
                    ),
                )
            is JourneyPlanResult.Unavailable ->
                ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(
                    JourneyPlanHttpResponse(
                        status = "UNAVAILABLE",
                        reason = result.reason,
                    ),
                )
        }
    }

    private fun JourneyItinerary.toHttp(arriveBy: String?): JourneyItineraryHttp {
        val httpLegs = legs.map { it.toHttp() }
        val estimate = itineraryEstimate(startTime, httpLegs)
        return JourneyItineraryHttp(
            durationSeconds = durationSeconds,
            legs = httpLegs,
            startTime = startTime,
            endTime = endTime,
            numberOfTransfers = numberOfTransfers,
            estimatedEndTime = estimate?.estimatedEndTime,
            estimatedDurationSeconds = estimate?.estimatedDurationSeconds,
            estimatedMissesArriveBy = estimatedMissesArriveBy(arriveBy, estimate?.estimatedEndTime),
        )
    }

    private fun JourneyLeg.toHttp(): JourneyLegHttp {
        val canonicalTripId = scheduleQueryService.canonicalTripIdForOtpTrip(tripId)
        val observation =
            journeyLegObservationService.observe(
                canonicalTripId = canonicalTripId,
                startTime = startTime,
                fromStopId = fromStopId,
                toStopId = toStopId,
            )
        return JourneyLegHttp(
            mode = mode,
            fromName = fromName,
            toName = toName,
            durationSeconds = durationSeconds,
            routeShortName = routeShortName,
            startTime = startTime,
            endTime = endTime,
            routeId = routeId,
            tripId = tripId,
            canonicalTripId = canonicalTripId,
            fromStopId = fromStopId,
            toStopId = toStopId,
            geometry = geometry.map { JourneyGeometryPointHttp(it.lat, it.lon) },
            geometryTruncated = geometryTruncated,
            serviceDate = observation?.serviceDate,
            freshness = observation?.freshness,
            delaySeconds = observation?.delaySeconds,
            estimatedStartTime = observation?.estimatedStartTime?.toString(),
            estimatedEndTime = observation?.estimatedEndTime?.toString(),
            operatesOnServiceDate = observation?.operatesOnServiceDate,
            sourceTimestamp = observation?.sourceTimestamp?.toString(),
            receivedAt = observation?.receivedAt?.toString(),
            fromPlatformCode = observation?.fromPlatformCode,
            toPlatformCode = observation?.toPlatformCode,
            fromStopCode = observation?.fromStopCode,
            toStopCode = observation?.toStopCode,
            fromLat = observation?.fromLat,
            fromLon = observation?.fromLon,
            toLat = observation?.toLat,
            toLon = observation?.toLon,
            fromCanonicalStopId = observation?.fromCanonicalStopId,
            toCanonicalStopId = observation?.toCanonicalStopId,
            canonicalRouteId = observation?.canonicalRouteId,
            routeExternalId = observation?.routeExternalId,
            providerId = observation?.providerId,
            feedId = observation?.feedId,
            fromStopHeadsign = observation?.fromStopHeadsign,
            toStopHeadsign = observation?.toStopHeadsign,
            fromArrivalTime = observation?.fromArrivalTime,
            fromDepartureTime = observation?.fromDepartureTime,
            toArrivalTime = observation?.toArrivalTime,
            toDepartureTime = observation?.toDepartureTime,
            fromPlannedArrivalAt = observation?.fromPlannedArrivalAt?.toString(),
            fromPlannedDepartureAt = observation?.fromPlannedDepartureAt?.toString(),
            toPlannedArrivalAt = observation?.toPlannedArrivalAt?.toString(),
            toPlannedDepartureAt = observation?.toPlannedDepartureAt?.toString(),
            fromTranslatedStopName = observation?.fromTranslatedStopName,
            toTranslatedStopName = observation?.toTranslatedStopName,
            intermediateStops = observation?.intermediateStops?.map { stop ->
                JourneyIntermediateStopHttp(
                    id = stop.id,
                    name = stop.name,
                    stopSequence = stop.stopSequence,
                    arrivalTime = stop.arrivalTime,
                    departureTime = stop.departureTime,
                    translatedStopName = stop.translatedStopName,
                    platformCode = stop.platformCode,
                    stopHeadsign = stop.stopHeadsign,
                    delaySeconds = stop.delaySeconds,
                    freshness = stop.freshness,
                    estimatedArrivalAt = stop.estimatedArrivalAt?.toString(),
                    estimatedDepartureAt = stop.estimatedDepartureAt?.toString(),
                    stopCode = stop.stopCode,
                    pickupType = stop.pickupType,
                    dropOffType = stop.dropOffType,
                    timepoint = stop.timepoint,
                    plannedArrivalAt = stop.plannedArrivalAt?.toString(),
                    plannedDepartureAt = stop.plannedDepartureAt?.toString(),
                    lat = stop.lat,
                    lon = stop.lon,
                    provenance = stop.provenance,
                    sourceTimestamp = stop.sourceTimestamp?.toString(),
                    receivedAt = stop.receivedAt?.toString(),
                )
            },
            intermediateStopsTruncated = observation?.intermediateStopsTruncated,
            headsign = observation?.headsign,
            routeLongName = observation?.routeLongName,
            provenance = observation?.provenance,
            timeZone = observation?.timeZone,
            color = observation?.color,
            textColor = observation?.textColor,
            agencyName = observation?.agencyName,
            agencyUrl = observation?.agencyUrl,
            agencyLang = observation?.agencyLang,
            tripShortName = observation?.tripShortName,
            directionId = observation?.directionId,
            fromPickupType = observation?.fromPickupType,
            fromDropOffType = observation?.fromDropOffType,
            toPickupType = observation?.toPickupType,
            toDropOffType = observation?.toDropOffType,
            blockId = observation?.blockId,
            fromTimepoint = observation?.fromTimepoint,
            toTimepoint = observation?.toTimepoint,
            wheelchairAccessible = observation?.wheelchairAccessible,
            bikesAllowed = observation?.bikesAllowed,
            serviceException = observation?.serviceException,
            serviceDays = observation?.serviceDays,
            serviceStartDate = observation?.serviceStartDate,
            serviceEndDate = observation?.serviceEndDate,
            addedServiceDates = observation?.addedServiceDates,
            removedServiceDates = observation?.removedServiceDates,
            serviceExceptionsTruncated = observation?.serviceExceptionsTruncated,
        )
    }
}

data class JourneyPlanHttpRequest(
    @field:NotNull
    @field:DecimalMin("-90.0")
    @field:DecimalMax("90.0")
    val fromLat: Double,
    @field:NotNull
    @field:DecimalMin("-180.0")
    @field:DecimalMax("180.0")
    val fromLon: Double,
    @field:NotNull
    @field:DecimalMin("-90.0")
    @field:DecimalMax("90.0")
    val toLat: Double,
    @field:NotNull
    @field:DecimalMin("-180.0")
    @field:DecimalMax("180.0")
    val toLon: Double,
    val departAt: Instant? = null,
    val arriveBy: Instant? = null,
)

data class JourneyPlanHttpResponse(
    val status: String,
    val itineraries: List<JourneyItineraryHttp> = emptyList(),
    val reason: String? = null,
)

data class JourneyItineraryHttp(
    val durationSeconds: Long,
    val legs: List<JourneyLegHttp>,
    val startTime: String? = null,
    val endTime: String? = null,
    val numberOfTransfers: Int? = null,
    val estimatedEndTime: String? = null,
    val estimatedDurationSeconds: Long? = null,
    val estimatedMissesArriveBy: Boolean? = null,
)

data class JourneyLegHttp(
    val mode: String,
    val fromName: String?,
    val toName: String?,
    val durationSeconds: Long,
    val routeShortName: String? = null,
    val startTime: String? = null,
    val endTime: String? = null,
    val routeId: String? = null,
    val tripId: String? = null,
    val canonicalTripId: String? = null,
    val fromStopId: String? = null,
    val toStopId: String? = null,
    val geometry: List<JourneyGeometryPointHttp> = emptyList(),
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
    /** Published boarding stop headsign. Blank or missing stays null. */
    val fromStopHeadsign: String? = null,
    /** Published alighting stop headsign. Blank or missing stays null. */
    val toStopHeadsign: String? = null,
    /** Published boarding arrival clock. Blank or missing stays null. GTFS hours beyond 24:00 stay on the service date. */
    val fromArrivalTime: String? = null,
    /** Published boarding departure clock. Blank or missing stays null. */
    val fromDepartureTime: String? = null,
    /** Published alighting arrival clock. Blank or missing stays null. */
    val toArrivalTime: String? = null,
    /** Published alighting departure clock. Blank or missing stays null. */
    val toDepartureTime: String? = null,
    /** Published boarding planned arrival instant. Missing stays null. */
    val fromPlannedArrivalAt: String? = null,
    /** Published boarding planned departure instant. Missing stays null. */
    val fromPlannedDepartureAt: String? = null,
    /** Published alighting planned arrival instant. Missing stays null. */
    val toPlannedArrivalAt: String? = null,
    /** Published alighting planned departure instant. Missing stays null. */
    val toPlannedDepartureAt: String? = null,
    /** Published Irish boarding stop name. Missing or identical to the published name stays null. */
    val fromTranslatedStopName: String? = null,
    /** Published Irish alighting stop name. Missing or identical to the published name stays null. */
    val toTranslatedStopName: String? = null,
    /** Published stops strictly between boarding and alighting. Missing or empty stays null. */
    val intermediateStops: List<JourneyIntermediateStopHttp>? = null,
    /** True when more intermediate stops exist past the published cap. Null when the list is absent. */
    val intermediateStopsTruncated: Boolean? = null,
    val headsign: String? = null,
    val routeLongName: String? = null,
    val provenance: String? = null,
    val timeZone: String? = null,
    val color: String? = null,
    val textColor: String? = null,
    /** Published agency name from the matched trip. Blank or missing stays null. */
    val agencyName: String? = null,
    /** Published agency URL from the matched trip when it is http or https. Blank, missing, and other schemes stay null. */
    val agencyUrl: String? = null,
    /** Published GTFS agency_lang from the matched trip. Blank, missing, or whitespace stays null. */
    val agencyLang: String? = null,
    /** Published GTFS trip short name from the matched trip. Blank or missing stays null. */
    val tripShortName: String? = null,
    /** Published GTFS direction of the matched trip. Null when unmatched or omitted. */
    val directionId: Int? = null,
    /** Published boarding pickup type 0-3. Missing or unknown stays null. */
    val fromPickupType: Int? = null,
    /** Published boarding drop-off type 0-3. Missing or unknown stays null. */
    val fromDropOffType: Int? = null,
    /** Published alighting pickup type 0-3. Missing or unknown stays null. */
    val toPickupType: Int? = null,
    /** Published alighting drop-off type 0-3. Missing or unknown stays null. */
    val toDropOffType: Int? = null,
    /** Published GTFS block_id from the matched trip. Blank or missing stays null. */
    val blockId: String? = null,
    /** Published boarding timepoint 0 or 1. Missing or unknown stays null. */
    val fromTimepoint: Int? = null,
    /** Published alighting timepoint 0 or 1. Missing or unknown stays null. */
    val toTimepoint: Int? = null,
    /** Published GTFS wheelchair_accessible 1 or 2. Blank, 0, and unknown stay null. */
    val wheelchairAccessible: Int? = null,
    /** Published GTFS bikes_allowed 1 or 2. Blank, 0, and unknown stay null. */
    val bikesAllowed: Int? = null,
    /** Published GTFS calendar_dates exception 1 or 2 for the matched trip. Missing stays null. */
    val serviceException: Int? = null,
    /** Published calendar weekdays from the matched trip. Missing calendar row or no set day stays null. */
    val serviceDays: List<String>? = null,
    /** Published calendar start date from the matched trip. Missing calendar row stays null. */
    val serviceStartDate: String? = null,
    /** Published calendar end date from the matched trip. Missing calendar row stays null. */
    val serviceEndDate: String? = null,
    /** Published calendar_dates type 1 dates from the matched trip. Missing stays null. */
    val addedServiceDates: List<String>? = null,
    /** Published calendar_dates type 2 dates from the matched trip. Missing stays null. */
    val removedServiceDates: List<String>? = null,
    /** True when the matched trip has more stored exception dates than the published cap. */
    val serviceExceptionsTruncated: Boolean? = null,
    /** Published boarding stop latitude. Missing or invalid stays null. */
    val fromLat: Double? = null,
    /** Published boarding stop longitude. Missing or invalid stays null. */
    val fromLon: Double? = null,
    /** Published alighting stop latitude. Missing or invalid stays null. */
    val toLat: Double? = null,
    /** Published alighting stop longitude. Missing or invalid stays null. */
    val toLon: Double? = null,
    /** Canonical boarding stop id from the matched schedule stop. Missing stays null. */
    val fromCanonicalStopId: String? = null,
    /** Canonical alighting stop id from the matched schedule stop. Missing stays null. */
    val toCanonicalStopId: String? = null,
    /** Canonical route id from the matched schedule trip. Missing stays null. */
    val canonicalRouteId: String? = null,
    /** Published GTFS route_id from the matched schedule trip. Blank stays null. */
    val routeExternalId: String? = null,
    /** Published provider id from the matched schedule trip. Blank stays null. */
    val providerId: String? = null,
    /** Published feed id from the matched schedule trip. Blank stays null. */
    val feedId: String? = null,
)

data class JourneyIntermediateStopHttp(
    val id: String,
    val name: String,
    val stopSequence: Int,
    val arrivalTime: String? = null,
    val departureTime: String? = null,
    val translatedStopName: String? = null,
    val platformCode: String? = null,
    val stopHeadsign: String? = null,
    /** Official delay in seconds when a fresh trip update applies. Null otherwise. */
    val delaySeconds: Int? = null,
    /** Stop freshness after the trip-update merge. */
    val freshness: String? = null,
    /** Estimated arrival ISO instant. Null without official delay evidence. */
    val estimatedArrivalAt: String? = null,
    /** Estimated departure ISO instant. Null without official delay evidence. */
    val estimatedDepartureAt: String? = null,
    /** Published GTFS stop_code. Blank or missing stays null. */
    val stopCode: String? = null,
    /** Published GTFS pickup_type 0-3. Missing or unknown stays null. */
    val pickupType: Int? = null,
    /** Published GTFS drop_off_type 0-3. Missing or unknown stays null. */
    val dropOffType: Int? = null,
    /** Published GTFS timepoint 0 or 1. Missing or unknown stays null. */
    val timepoint: Int? = null,
    /** Published planned arrival ISO instant. Missing stays null. */
    val plannedArrivalAt: String? = null,
    /** Published planned departure ISO instant. Missing stays null. */
    val plannedDepartureAt: String? = null,
    /** Published stop latitude. Missing or invalid stays null. */
    val lat: Double? = null,
    /** Published stop longitude. Missing or invalid stays null. */
    val lon: Double? = null,
    /** Data origin for this stop after the trip-update merge. Blank stays null. */
    val provenance: String? = null,
    /** Observation ISO timestamp. Null when this stop stayed schedule-only. */
    val sourceTimestamp: String? = null,
    /** Receipt ISO timestamp. Null when this stop stayed schedule-only. */
    val receivedAt: String? = null,
)

data class JourneyGeometryPointHttp(
    val lat: Double,
    val lon: Double,
)
