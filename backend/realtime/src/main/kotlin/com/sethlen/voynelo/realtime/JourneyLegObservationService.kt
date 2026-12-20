package com.sethlen.voynelo.realtime // pragma: allowlist secret

import com.sethlen.voynelo.ingestion.ScheduleNotFoundException // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.ScheduleQueryService // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.TripDetailResponse // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.TripStopTime // pragma: allowlist secret
import org.springframework.stereotype.Service
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Attaches published trip-update state to a planner leg.
 * Missing trip matches stay absent. Delay and cancellation come only from the
 * same trip-detail merge used by departure boards. Uncertainty is not invented.
 */
@Service
class JourneyLegObservationService(
    private val scheduleQueryService: ScheduleQueryService,
    private val tripDetailMergeService: TripDetailMergeService,
) {
    fun observe(
        canonicalTripId: String?,
        startTime: String?,
        fromStopId: String?,
        toStopId: String?,
    ): JourneyLegObservation? {
        val tripId = canonicalTripId?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val instant = startTime?.trim()?.takeIf { it.isNotEmpty() }?.let { runCatching { Instant.parse(it) }.getOrNull() }
            ?: return null
        val zoneName =
            runCatching { scheduleQueryService.tripById(tripId, null).timeZone }
                .getOrElse { return null }
        val zone = runCatching { ZoneId.of(zoneName) }.getOrDefault(ZoneId.of("UTC"))
        val localDate = instant.atZone(zone).toLocalDate()
        val detail = tripForLeg(tripId, localDate) ?: return null
        val fromStop = matchStop(detail.stopTimes, fromStopId)
        val toStop = matchStop(detail.stopTimes, toStopId)
        val intermediate = publishedIntermediateStops(detail.stopTimes, fromStop, toStop)
        return JourneyLegObservation(
            serviceDate = detail.serviceDate?.toString(),
            freshness = detail.freshness,
            delaySeconds = fromStop?.delaySeconds ?: toStop?.delaySeconds,
            estimatedStartTime = fromStop?.estimatedDepartureAt ?: fromStop?.estimatedArrivalAt,
            estimatedEndTime = toStop?.estimatedArrivalAt ?: toStop?.estimatedDepartureAt,
            operatesOnServiceDate = detail.operatesOnServiceDate,
            sourceTimestamp = detail.sourceTimestamp,
            receivedAt = detail.receivedAt,
            fromPlatformCode = fromStop?.platformCode,
            toPlatformCode = toStop?.platformCode,
            fromStopCode = fromStop?.stopCode?.trim()?.takeIf { it.isNotEmpty() },
            toStopCode = toStop?.stopCode?.trim()?.takeIf { it.isNotEmpty() },
            fromLat = publishedStopCoordinate(fromStop)?.first,
            fromLon = publishedStopCoordinate(fromStop)?.second,
            toLat = publishedStopCoordinate(toStop)?.first,
            toLon = publishedStopCoordinate(toStop)?.second,
            fromCanonicalStopId = fromStop?.id?.trim()?.takeIf { it.isNotEmpty() },
            toCanonicalStopId = toStop?.id?.trim()?.takeIf { it.isNotEmpty() },
            canonicalRouteId = detail.routeId.trim().takeIf { it.isNotEmpty() },
            routeExternalId = detail.routeExternalId?.trim()?.takeIf { it.isNotEmpty() },
            providerId = detail.providerId.trim().takeIf { it.isNotEmpty() },
            feedId = detail.feedId.trim().takeIf { it.isNotEmpty() },
            fromStopHeadsign = fromStop?.stopHeadsign?.trim()?.takeIf { it.isNotEmpty() },
            toStopHeadsign = toStop?.stopHeadsign?.trim()?.takeIf { it.isNotEmpty() },
            fromArrivalTime = publishedClock(fromStop?.arrivalTime),
            fromDepartureTime = publishedClock(fromStop?.departureTime),
            toArrivalTime = publishedClock(toStop?.arrivalTime),
            toDepartureTime = publishedClock(toStop?.departureTime),
            fromPlannedArrivalAt = fromStop?.plannedArrivalAt,
            fromPlannedDepartureAt = fromStop?.plannedDepartureAt,
            toPlannedArrivalAt = toStop?.plannedArrivalAt,
            toPlannedDepartureAt = toStop?.plannedDepartureAt,
            fromTranslatedStopName = publishedIrishStopName(fromStop),
            toTranslatedStopName = publishedIrishStopName(toStop),
            headsign = detail.headsign?.trim()?.takeIf { it.isNotEmpty() },
            routeLongName = detail.routeLongName?.trim()?.takeIf { it.isNotEmpty() },
            provenance = detail.provenance.trim().takeIf { it.isNotEmpty() },
            timeZone = detail.timeZone.trim().takeIf { it.isNotEmpty() },
            color = detail.color?.trim()?.takeIf { it.isNotEmpty() },
            textColor = detail.textColor?.trim()?.takeIf { it.isNotEmpty() },
            agencyName = detail.agencyName?.trim()?.takeIf { it.isNotEmpty() },
            agencyUrl = publishedAgencyUrl(detail.agencyUrl),
            agencyLang = publishedAgencyLang(detail.agencyLang),
            tripShortName = detail.tripShortName?.trim()?.takeIf { it.isNotEmpty() },
            directionId = detail.directionId,
            fromPickupType = fromStop?.pickupType,
            fromDropOffType = fromStop?.dropOffType,
            toPickupType = toStop?.pickupType,
            toDropOffType = toStop?.dropOffType,
            blockId = detail.blockId?.trim()?.takeIf { it.isNotEmpty() },
            fromTimepoint = publishedTimepoint(fromStop?.timepoint),
            toTimepoint = publishedTimepoint(toStop?.timepoint),
            wheelchairAccessible = detail.wheelchairAccessible?.takeIf { it == 1 || it == 2 },
            bikesAllowed = detail.bikesAllowed?.takeIf { it == 1 || it == 2 },
            serviceException = detail.serviceException?.takeIf { it == 1 || it == 2 },
            serviceDays = detail.serviceDays?.map { it.trim() }?.filter { it.isNotEmpty() }?.takeIf { it.isNotEmpty() },
            serviceStartDate = detail.serviceStartDate?.trim()?.takeIf { it.isNotEmpty() },
            serviceEndDate = detail.serviceEndDate?.trim()?.takeIf { it.isNotEmpty() },
            addedServiceDates = publishedDates(detail.addedServiceDates),
            removedServiceDates = publishedDates(detail.removedServiceDates),
            serviceExceptionsTruncated = detail.serviceExceptionsTruncated,
            intermediateStops = intermediate.first,
            intermediateStopsTruncated = intermediate.second,
        )
    }

    private fun tripForLeg(
        tripId: String,
        localDate: LocalDate,
    ): TripDetailResponse? {
        val sameDay = loadTrip(tripId, localDate) ?: return null
        if (sameDay.operatesOnServiceDate != false) { // pragma: allowlist secret
            return sameDay
        }
        val previous = loadTrip(tripId, localDate.minusDays(1))
        return if (previous?.operatesOnServiceDate == true) previous else sameDay
    }

    private fun loadTrip(
        tripId: String,
        serviceDate: LocalDate,
    ): TripDetailResponse? =
        try {
            tripDetailMergeService.tripById(tripId, serviceDate)
        } catch (_: ScheduleNotFoundException) {
            null
        }

    private fun matchStop(
        stops: List<TripStopTime>,
        otpStopId: String?,
    ): TripStopTime? {
        val raw = otpStopId?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val matches =
            stops.filter { stop ->
                raw == stop.externalId ||
                    raw == stop.id ||
                    raw.endsWith(":" + stop.externalId)
            }
        return matches.singleOrNull()
    }
}

data class JourneyLegObservation(
    val serviceDate: String?,
    val freshness: String?,
    val delaySeconds: Int?,
    val estimatedStartTime: Instant?,
    val estimatedEndTime: Instant?,
    val operatesOnServiceDate: Boolean?,
    val sourceTimestamp: Instant? = null,
    val receivedAt: Instant? = null,
    /** Published boarding platform. Blank or missing stays null. */
    val fromPlatformCode: String? = null,
    /** Published alighting platform. Blank or missing stays null. */
    val toPlatformCode: String? = null,
    /** Published boarding stop code. Blank or missing stays null. */
    val fromStopCode: String? = null,
    /** Published alighting stop code. Blank or missing stays null. */
    val toStopCode: String? = null,
    /** Published boarding stop headsign. Blank or missing stays null. */
    val fromStopHeadsign: String? = null,
    /** Published alighting stop headsign. Blank or missing stays null. */
    val toStopHeadsign: String? = null,
    /** Published boarding arrival clock. Blank or missing stays null. */
    val fromArrivalTime: String? = null,
    /** Published boarding departure clock. Blank or missing stays null. */
    val fromDepartureTime: String? = null,
    /** Published alighting arrival clock. Blank or missing stays null. */
    val toArrivalTime: String? = null,
    /** Published alighting departure clock. Blank or missing stays null. */
    val toDepartureTime: String? = null,
    /** Published boarding planned arrival instant. Missing stays null. */
    val fromPlannedArrivalAt: Instant? = null,
    /** Published boarding planned departure instant. Missing stays null. */
    val fromPlannedDepartureAt: Instant? = null,
    /** Published alighting planned arrival instant. Missing stays null. */
    val toPlannedArrivalAt: Instant? = null,
    /** Published alighting planned departure instant. Missing stays null. */
    val toPlannedDepartureAt: Instant? = null,
    /** Published trip headsign. Blank or missing stays null. */
    val headsign: String? = null,
    /** Published route long name from the matched trip. Blank or missing stays null. */
    val routeLongName: String? = null,
    /** Published trip data-origin token. Blank stays null. */
    val provenance: String? = null,
    /** Published agency timezone. Blank stays null. */
    val timeZone: String? = null,
    /** Published GTFS route_color from the matched trip. Blank or invalid stays null. */
    val color: String? = null,
    /** Published GTFS route_text_color from the matched trip. Blank or invalid stays null. */
    val textColor: String? = null,
    /** Published agency name from the matched trip. Blank or missing stays null. */
    val agencyName: String? = null,
    /** Published agency URL when it is http or https. Blank, missing, and other schemes stay null. */
    val agencyUrl: String? = null,
    /** Published GTFS agency_lang from the matched trip. Blank, missing, or whitespace stays null. */
    val agencyLang: String? = null,
    /** Published GTFS trip short name from the matched trip. Blank or missing stays null. */
    val tripShortName: String? = null,
    /** Published GTFS direction of the matched trip. Null when the trip omits it. */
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
    val serviceExceptionsTruncated: Boolean = false, // pragma: allowlist secret
    /** Published Irish boarding stop name. Missing or identical to the published name stays null. */
    val fromTranslatedStopName: String? = null,
    /** Published Irish alighting stop name. Missing or identical to the published name stays null. */
    val toTranslatedStopName: String? = null,
    /** Published stops strictly between boarding and alighting. Missing or empty stays null. */
    val intermediateStops: List<JourneyIntermediateStop>? = null,
    /** True when more intermediate stops exist past the published cap. */
    val intermediateStopsTruncated: Boolean = false, // pragma: allowlist secret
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

/** Published stop between the matched boarding and alighting stops. */
data class JourneyIntermediateStop(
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
    /** Estimated arrival from published time plus official delay. Null without delay evidence. */
    val estimatedArrivalAt: Instant? = null,
    /** Estimated departure from published time plus official delay. Null without delay evidence. */
    val estimatedDepartureAt: Instant? = null,
    /** Published GTFS stop_code. Blank or missing stays null. */
    val stopCode: String? = null,
    /** Published GTFS pickup_type 0-3. Missing or unknown stays null. */
    val pickupType: Int? = null,
    /** Published GTFS drop_off_type 0-3. Missing or unknown stays null. */
    val dropOffType: Int? = null,
    /** Published GTFS timepoint 0 or 1. Missing or unknown stays null. */
    val timepoint: Int? = null,
    /** Published planned arrival instant. Missing stays null. */
    val plannedArrivalAt: Instant? = null,
    /** Published planned departure instant. Missing stays null. */
    val plannedDepartureAt: Instant? = null,
    /** Published stop latitude. Missing or invalid stays null. */
    val lat: Double? = null,
    /** Published stop longitude. Missing or invalid stays null. */
    val lon: Double? = null,
    /** Data origin for this stop after the trip-update merge. Blank stays null. */
    val provenance: String? = null,
    /** Observation time of the applied trip update. Null when this stop stayed schedule-only. */
    val sourceTimestamp: Instant? = null,
    /** Receipt time of the trip-update feed. Null when this stop stayed schedule-only. */
    val receivedAt: Instant? = null,
)

/** Irish stop name only when the matched stop publishes one that differs from its published name. */
private fun publishedIrishStopName(stop: TripStopTime?): String? {
    if (stop == null) return null
    val value = stop.translatedStopName?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    if (value == stop.name.trim()) return null
    return value
}

/** GTFS timepoint is 0 approximate or 1 exact. Blank, missing, and other values stay unpublished. */
private fun publishedTimepoint(value: Int?): Int? = value?.takeIf { it == 0 || it == 1 }

/** Published stop coordinates only when both values are finite and inside the geographic range. */
private fun publishedStopCoordinate(stop: TripStopTime?): Pair<Double, Double>? {
    val lat = stop?.lat ?: return null
    val lon = stop.lon ?: return null
    if (!lat.isFinite() || !lon.isFinite()) return null
    if (lat !in -90.0..90.0 || lon !in -180.0..180.0) return null
    return lat to lon
}

/** Publish GTFS agency_lang only when the stored value is nonblank and has no whitespace. */
private fun publishedAgencyLang(raw: String?): String? {
    val value = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    if (value.any { it.isWhitespace() }) return null
    return value
}

/** Publish an agency URL only when the stored value is http or https and has no whitespace. */
private fun publishedAgencyUrl(raw: String?): String? {
    val value = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    if (value.any { it.isWhitespace() }) return null
    val scheme = value.substringBefore("://", missingDelimiterValue = "").lowercase()
    if (scheme != "http" && scheme != "https") return null
    return value
}

private fun publishedDates(dates: List<String>?): List<String>? =
    dates?.map { it.trim() }?.filter { it.isNotEmpty() }?.takeIf { it.isNotEmpty() }

private fun publishedClock(raw: String?): String? =
    raw?.trim()?.takeIf { it.isNotEmpty() }

internal const val MAX_INTERMEDIATE_STOPS = 40

private fun publishedIntermediateStops(
    stops: List<TripStopTime>,
    fromStop: TripStopTime?,
    toStop: TripStopTime?,
): Pair<List<JourneyIntermediateStop>?, Boolean> {
    if (fromStop == null || toStop == null) return null to false // pragma: allowlist secret
    if (fromStop.stopSequence >= toStop.stopSequence) return null to false // pragma: allowlist secret
    val between =
        stops
            .filter { it.stopSequence > fromStop.stopSequence && it.stopSequence < toStop.stopSequence }
            .sortedBy { it.stopSequence }
            .mapNotNull { stop ->
                val name = stop.name.trim().takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                JourneyIntermediateStop(
                    id = stop.id,
                    name = name,
                    stopSequence = stop.stopSequence,
                    arrivalTime = publishedClock(stop.arrivalTime),
                    departureTime = publishedClock(stop.departureTime),
                    translatedStopName = publishedIrishStopName(stop),
                    platformCode = stop.platformCode?.trim()?.takeIf { it.isNotEmpty() },
                    stopHeadsign = stop.stopHeadsign?.trim()?.takeIf { it.isNotEmpty() },
                    delaySeconds = stop.delaySeconds,
                    freshness = stop.freshness.trim().takeIf { it.isNotEmpty() },
                    estimatedArrivalAt = stop.estimatedArrivalAt,
                    estimatedDepartureAt = stop.estimatedDepartureAt,
                    stopCode = stop.stopCode?.trim()?.takeIf { it.isNotEmpty() },
                    pickupType = stop.pickupType,
                    dropOffType = stop.dropOffType,
                    timepoint = publishedTimepoint(stop.timepoint),
                    plannedArrivalAt = stop.plannedArrivalAt,
                    plannedDepartureAt = stop.plannedDepartureAt,
                    lat = publishedStopCoordinate(stop)?.first,
                    lon = publishedStopCoordinate(stop)?.second,
                    provenance = stop.provenance.trim().takeIf { it.isNotEmpty() },
                    sourceTimestamp = stop.sourceTimestamp,
                    receivedAt = stop.receivedAt,
                )
            }
    if (between.isEmpty()) return null to false // pragma: allowlist secret
    val truncated = between.size > MAX_INTERMEDIATE_STOPS
    return between.take(MAX_INTERMEDIATE_STOPS) to truncated
}
