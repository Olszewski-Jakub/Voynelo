package com.sethlen.voynelo.shared.domain // pragma: allowlist secret

import kotlinx.serialization.Serializable

@Serializable
data class NearbyStopsResponse(
    val lat: Double,
    val lon: Double,
    val radiusM: Int,
    val stops: List<NearbyStop> = emptyList(),
)

@Serializable
data class NearbyStop(
    val id: String,
    val externalId: String,
    val name: String,
    val lat: Double? = null,
    val lon: Double? = null,
    val distanceM: Double,
    val providerId: String,
    val feedId: String,
    val platformCode: String? = null,
    val stopCode: String? = null,
    val translatedStopName: String? = null,
    val timeZone: String? = null,
    val snapshotId: String? = null,
    val nextDeparture: NearbyNextDeparture? = null,
)

@Serializable
data class NearbyNextDeparture(
    val tripId: String,
    val routeId: String,
    val routeShortName: String? = null,
    val routeLongName: String? = null,
    val headsign: String? = null,
    val departureTime: String,
    val departureTimeSeconds: Int,
    val freshness: String,
    val serviceDate: String,
    val timeZone: String,
    val minutesUntil: Int,
    val delaySeconds: Int? = null,
    val provenance: String? = null,
    val plannedDepartureAt: String? = null,
    val estimatedDepartureAt: String? = null,
    val mode: String? = null,
    val sourceTimestamp: String? = null,
    val receivedAt: String? = null,
    val platformCode: String? = null,
    val color: String? = null,
    val textColor: String? = null,
    val agencyName: String? = null,
    val agencyUrl: String? = null,
    val agencyLang: String? = null,
    val tripShortName: String? = null,
    val pickupType: Int? = null,
    val dropOffType: Int? = null,
    val stopHeadsign: String? = null,
    val directionId: Int? = null,
    val blockId: String? = null,
    val timepoint: Int? = null,
    val wheelchairAccessible: Int? = null,
    val bikesAllowed: Int? = null,
    val serviceException: Int? = null,
    val serviceDays: List<String>? = null,
    val serviceStartDate: String? = null,
    val serviceEndDate: String? = null,
    val addedServiceDates: List<String>? = null,
    val removedServiceDates: List<String>? = null,
    val serviceExceptionsTruncated: Boolean? = null,
    val arrivalTime: String? = null,
    val arrivalTimeSeconds: Int? = null,
)

/** Honest nearby-row copy for the next published departure. */
fun nearbyNextDepartureLabel(
    stop: NearbyStop,
    copy: ScheduleCopy = ScheduleCopy(),
    nowEpochMs: Long? = null,
): String {
    val next = stop.nextDeparture ?: return copy.noRemainingDeparture
    val route = next.routeShortName?.takeIf { it.isNotBlank() } ?: next.routeId.substringAfterLast('/')
    val mode = publishedModeLabel(next.mode, copy)?.let { " · $it" }.orEmpty()
    val headsign =
        (next.headsign?.takeIf { it.isNotBlank() } ?: next.stopHeadsign?.takeIf { it.isNotBlank() })
            ?.let { " · $it" }
            .orEmpty()
    val countdown = departureCountdownLabel(nearbyCountdownMinutes(next, nowEpochMs), copy)
    if (next.freshness.equals("CANCELLED", ignoreCase = true)) {
        return "$route$mode$headsign · ${copy.cancelledWord} · ${next.departureTime} · ${publishedFreshnessLabel(next.freshness, copy)}"
    }
    val delay = departureDelayLabel(next.delaySeconds, copy)?.let { " · $it" }.orEmpty()
    val countdownPart = countdown?.let { " · $it" }.orEmpty()
    return "$route$mode$headsign$countdownPart · ${next.departureTime}$delay · ${publishedFreshnessLabel(next.freshness, copy)}"
}

/** Catalog mode label. A missing mode stays absent. An unrecognized published token stays as published. */
fun publishedModeLabel(
    raw: String?,
    copy: ScheduleCopy = ScheduleCopy(),
): String? {
    val token = raw?.trim().orEmpty()
    if (token.isEmpty()) return null
    return when (token.uppercase()) {
        "TRAM" -> copy.modeTram
        "SUBWAY" -> copy.modeSubway
        "RAIL" -> copy.modeRail
        "BUS" -> copy.modeBus
        "FERRY" -> copy.modeFerry
        "CABLE_TRAM" -> copy.modeCableTram
        "AERIAL_LIFT" -> copy.modeAerialLift
        "FUNICULAR" -> copy.modeFunicular
        "TROLLEYBUS" -> copy.modeTrolleybus
        "MONORAIL" -> copy.modeMonorail
        "COACH" -> copy.modeCoach
        "WALK" -> copy.modeWalk
        else -> token
    }
}

/** Catalog alert cause. A missing cause stays absent. An unrecognized published token stays as published. */
fun publishedAlertCauseLabel(
    raw: String?,
    copy: ScheduleCopy = ScheduleCopy(),
): String? {
    val token = raw?.trim().orEmpty()
    if (token.isEmpty()) return null
    return when (token.uppercase()) {
        "UNKNOWN_CAUSE" -> copy.causeUnknown
        "OTHER_CAUSE" -> copy.causeOther
        "TECHNICAL_PROBLEM" -> copy.causeTechnical
        "STRIKE" -> copy.causeStrike
        "DEMONSTRATION" -> copy.causeDemonstration
        "ACCIDENT" -> copy.causeAccident
        "HOLIDAY" -> copy.causeHoliday
        "WEATHER" -> copy.causeWeather
        "MAINTENANCE" -> copy.causeMaintenance
        "CONSTRUCTION" -> copy.causeConstruction
        "POLICE_ACTIVITY" -> copy.causePolice
        "MEDICAL_EMERGENCY" -> copy.causeMedical
        else -> token
    }
}

/** Catalog alert effect. A missing effect stays absent. An unrecognized published token stays as published. */
fun publishedAlertEffectLabel(
    raw: String?,
    copy: ScheduleCopy = ScheduleCopy(),
): String? {
    val token = raw?.trim().orEmpty()
    if (token.isEmpty()) return null
    return when (token.uppercase()) {
        "NO_SERVICE" -> copy.effectNoService
        "REDUCED_SERVICE" -> copy.effectReduced
        "SIGNIFICANT_DELAYS" -> copy.effectDelays
        "DETOUR" -> copy.effectDetour
        "ADDITIONAL_SERVICE" -> copy.effectAdditional
        "MODIFIED_SERVICE" -> copy.effectModified
        "OTHER_EFFECT" -> copy.effectOther
        "UNKNOWN_EFFECT" -> copy.effectUnknown
        "STOP_MOVED" -> copy.effectStopMoved
        "NO_EFFECT" -> copy.effectNone
        "ACCESSIBILITY_ISSUE" -> copy.effectAccessibility
        else -> token
    }
}

/** Catalog vehicle stop status. A missing status stays absent. An unrecognized published token stays as published. */
fun publishedVehicleStatusLabel(
    raw: String?,
    copy: ScheduleCopy = ScheduleCopy(),
): String? {
    val token = raw?.trim().orEmpty()
    if (token.isEmpty()) return null
    return when (token.uppercase()) {
        "INCOMING_AT" -> copy.statusIncoming
        "STOPPED_AT" -> copy.statusStopped
        "IN_TRANSIT_TO" -> copy.statusInTransit
        else -> token
    }
}

/** Catalog freshness label. An unrecognized published token stays as published. */
fun publishedFreshnessLabel(
    raw: String?,
    copy: ScheduleCopy = ScheduleCopy(),
): String {
    val token = raw?.trim().orEmpty()
    return when (token.uppercase()) {
        "SCHEDULED" -> copy.freshnessScheduled
        "LIVE_OPERATOR" -> copy.freshnessLiveOperator
        "PREDICTED" -> copy.freshnessPredicted
        "STALE" -> copy.freshnessStale
        "CANCELLED" -> copy.freshnessCancelled
        "", "UNKNOWN" -> copy.freshnessUnknown
        else -> token
    }
}

/** Nearby countdown from the official instant when one is published, otherwise the API minute count. */
fun nearbyCountdownMinutes(
    next: NearbyNextDeparture,
    nowEpochMs: Long?,
): Int? {
    val hasInstant =
        !next.estimatedDepartureAt.isNullOrBlank() || !next.plannedDepartureAt.isNullOrBlank()
    if (nowEpochMs != null && hasInstant) {
        return departureCountdownMinutes(
            freshness = next.freshness,
            plannedDepartureAt = next.plannedDepartureAt,
            estimatedDepartureAt = next.estimatedDepartureAt,
            nowEpochMs = nowEpochMs,
        )
    }
    if (next.freshness.equals("CANCELLED", ignoreCase = true)) return null
    if (next.minutesUntil > 90) return null
    return next.minutesUntil.coerceAtLeast(0)
}

/** Official delay copy. Null or zero delay stays absent; never invented. */
fun departureDelayLabel(
    delaySeconds: Int?,
    copy: ScheduleCopy = ScheduleCopy(),
): String? {
    val delay = delaySeconds ?: return null
    if (delay == 0) return null
    val abs = kotlin.math.abs(delay)
    val minutes = abs / 60
    val seconds = abs % 60
    val magnitude =
        when {
            minutes > 0 && seconds == 0 -> if (minutes == 1) copy.delayOneMinute else copy.delayMinutes(minutes)
            minutes > 0 -> copy.delayMinutesSeconds(minutes, seconds)
            else -> copy.delaySeconds(seconds)
        }
    return if (delay > 0) "+$magnitude" else "-$magnitude"
}

/** Board time plus published scheduled time and delay when the API reports them. */
fun departureBoardTimeLabel(
    departureTime: String,
    scheduledDepartureTime: String?,
    delaySeconds: Int?,
    freshness: String? = null,
    copy: ScheduleCopy = ScheduleCopy(),
): String {
    if (freshness.equals("CANCELLED", ignoreCase = true)) {
        val scheduled = scheduledDepartureTime?.trim()?.takeIf { it.isNotEmpty() } ?: departureTime
        return copy.cancelledScheduled(scheduled)
    }
    val scheduled = scheduledDepartureTime?.trim()?.takeIf { it.isNotEmpty() }
    val delay = departureDelayLabel(delaySeconds, copy)
    return when {
        scheduled != null && scheduled != departureTime && delay != null ->
            "$departureTime · ${copy.scheduled(scheduled)} · $delay"
        scheduled != null && scheduled != departureTime ->
            "$departureTime · ${copy.scheduled(scheduled)}"
        delay != null -> "$departureTime · $delay"
        else -> departureTime
    }
}

/** Planned and estimated ISO instants when the API reports them. Missing estimates stay absent. */
fun departureInstantCaption(
    plannedDepartureAt: String?,
    estimatedDepartureAt: String?,
    copy: ScheduleCopy = ScheduleCopy(),
): String? {
    val planned = plannedDepartureAt?.trim()?.takeIf { it.isNotEmpty() }
    val estimated = estimatedDepartureAt?.trim()?.takeIf { it.isNotEmpty() }
    return when {
        planned != null && estimated != null -> copy.plannedEstimated(planned, estimated)
        planned != null -> copy.planned(planned)
        estimated != null -> copy.estimated(estimated)
        else -> null
    }
}

/**
 * Countdown for a planner intermediate stop.
 * Prefers the official estimated departure, then the estimated arrival, then the
 * published planned departure or arrival. Cancelled, past, missing, and
 * more-than-90-minute times stay unmarked.
 */
fun plannerIntermediateCountdownMinutes(
    freshness: String?,
    estimatedDepartureAt: String?,
    estimatedArrivalAt: String?,
    plannedDepartureAt: String?,
    plannedArrivalAt: String?,
    nowEpochMs: Long,
): Int? {
    return departureCountdownMinutes(
        freshness = freshness ?: "SCHEDULED",
        plannedDepartureAt = plannedDepartureAt?.trim()?.takeIf { it.isNotEmpty() } ?: plannedArrivalAt,
        estimatedDepartureAt = estimatedDepartureAt?.trim()?.takeIf { it.isNotEmpty() } ?: estimatedArrivalAt,
        nowEpochMs = nowEpochMs,
    )
}

/**
 * Countdown for a planner transit leg.
 * Walk legs stay unmarked. The official estimated start is preferred, then the
 * published planned departure, then the routing-engine start. Cancelled, past,
 * missing, and more-than-90-minute departures stay unmarked.
 */
fun plannerLegCountdownMinutes(
    mode: String?,
    freshness: String?,
    estimatedStartTime: String?,
    plannedDepartureAt: String?,
    startTime: String?,
    nowEpochMs: Long,
): Int? {
    val normalized = mode?.trim()?.uppercase().orEmpty()
    if (normalized.isEmpty() || normalized == "WALK") return null
    val planned = plannedDepartureAt?.trim()?.takeIf { it.isNotEmpty() } ?: startTime
    return departureCountdownMinutes(
        freshness = freshness ?: "SCHEDULED",
        plannedDepartureAt = planned,
        estimatedDepartureAt = estimatedStartTime,
        nowEpochMs = nowEpochMs,
    )
}

/**
 * Minutes until a published departure instant.
 * Prefers the official estimated instant, then the planned instant.
 * Cancelled rows, missing or unreadable instants, and instants already past stay absent.
 * The countdown is omitted when the departure is more than 90 minutes away, so a full-day
 * timetable keeps the published clock as the primary time.
 */
fun departureCountdownMinutes(
    freshness: String?,
    plannedDepartureAt: String?,
    estimatedDepartureAt: String?,
    nowEpochMs: Long,
): Int? {
    if (freshness.equals("CANCELLED", ignoreCase = true)) return null
    val instant =
        parsePublishedInstantEpochMs(estimatedDepartureAt)
            ?: parsePublishedInstantEpochMs(plannedDepartureAt)
            ?: return null
    val deltaMs = instant - nowEpochMs
    if (deltaMs < 0L) return null
    val minutes = (deltaMs / 60_000L).toInt()
    if (minutes > 90) return null
    return minutes
}

fun departureCountdownLabel(
    minutesUntil: Int?,
    copy: ScheduleCopy = ScheduleCopy(),
): String? {
    val minutes = minutesUntil ?: return null
    if (minutes < 0) return null
    return when (minutes) {
        0 -> copy.due
        1 -> copy.inOneMinute
        else -> copy.inMinutes(minutes)
    }
}

/** Parses a published ISO instant. Unreadable values stay absent. */
fun parsePublishedInstantEpochMs(raw: String?): Long? {
    val value = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val match =
        Regex(
            """^(\d{4})-(\d{2})-(\d{2})T(\d{2}):(\d{2}):(\d{2})(?:\.\d+)?(Z|[+-]\d{2}:\d{2})$""",
        ).matchEntire(value) ?: return null
    val year = match.groupValues[1].toInt()
    val month = match.groupValues[2].toInt()
    val day = match.groupValues[3].toInt()
    val hour = match.groupValues[4].toInt()
    val minute = match.groupValues[5].toInt()
    val second = match.groupValues[6].toInt()
    if (month !in 1..12 || day !in 1..31 || hour !in 0..23 || minute !in 0..59 || second !in 0..59) return null
    val zone = match.groupValues[7]
    val offsetMinutes =
        if (zone == "Z") {
            0
        } else {
            val sign = if (zone.startsWith("-")) -1 else 1
            val offsetHour = zone.substring(1, 3).toInt()
            val offsetMinute = zone.substring(4, 6).toInt()
            if (offsetHour !in 0..18 || offsetMinute !in 0..59) return null
            sign * (offsetHour * 60 + offsetMinute)
        }
    val days = daysFromCivil(year, month, day) ?: return null
    val localSeconds = days * 86_400L + hour * 3_600L + minute * 60L + second
    return (localSeconds - offsetMinutes * 60L) * 1_000L
}

private fun daysFromCivil(year: Int, month: Int, day: Int): Long? {
    val leap = year % 4 == 0 && (year % 100 != 0 || year % 400 == 0)
    val monthDays = intArrayOf(31, if (leap) 29 else 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)
    if (day > monthDays[month - 1]) return null
    var y = year
    var m = month
    y -= if (m <= 2) 1 else 0
    val era = if (y >= 0) y / 400 else (y - 399) / 400
    val yoe = y - era * 400
    val doy = (153 * (m + if (m > 2) -3 else 9) + 2) / 5 + day - 1
    val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
    return era * 146_097L + doe - 719_468L
}

/** Published platform label. Blank or missing platform stays absent. */
fun nearbyPlatformLabel(
    stop: NearbyStop,
    copy: ScheduleCopy = ScheduleCopy(),
): String? = publishedPlatformLabel(stop.nextDeparture?.platformCode ?: stop.platformCode, copy)

/** Published agency timezone. Blank or missing timezone stays absent. */
fun nearbyTimeZoneLabel(stop: NearbyStop): String? =
    (stop.timeZone ?: stop.nextDeparture?.timeZone)?.trim()?.takeIf { it.isNotEmpty() }

/** Published route long name. Blank or missing name stays absent. */
fun publishedRouteLongName(name: String?): String? =
    name?.trim()?.takeIf { it.isNotEmpty() }

/** Published nearby next-departure route long name. Blank or missing stays absent. */
fun nearbyRouteLongNameLabel(stop: NearbyStop): String? =
    publishedRouteLongName(stop.nextDeparture?.routeLongName)

/** Published nearby next-departure agency name. Blank or missing stays absent. */
fun nearbyAgencyNameLabel(stop: NearbyStop): String? =
    publishedAgencyName(stop.nextDeparture?.agencyName)

fun nearbyAgencyUrlLabel(stop: NearbyStop): String? =
    publishedAgencyUrl(stop.nextDeparture?.agencyUrl)

fun nearbyAgencyLangLabel(stop: NearbyStop): String? =
    publishedAgencyLang(stop.nextDeparture?.agencyLang)

/** Published stop code label. Blank or missing code stays absent. */
fun publishedStopCodeLabel(
    stopCode: String?,
    copy: ScheduleCopy = ScheduleCopy(),
): String? = stopCode?.trim()?.takeIf { it.isNotEmpty() }?.let { copy.stopCode(it) }

/** Published agency name. Blank or missing stays absent. */
fun publishedAgencyName(raw: String?): String? = raw?.trim()?.takeIf { it.isNotEmpty() }

/** Published Irish stop name. Blank, missing, or identical to the published name stays absent. */
fun publishedTranslatedStopName(
    publishedName: String?,
    translated: String?,
): String? {
    val value = translated?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    if (value == publishedName?.trim()) return null
    return value
}

/** Published agency URL only when it is http or https and has no whitespace. */
fun publishedAgencyUrl(raw: String?): String? {
    val value = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    if (value.any { it.isWhitespace() }) return null
    val scheme = value.substringBefore("://", missingDelimiterValue = "").lowercase()
    if (scheme != "http" && scheme != "https") return null
    return value
}

/** Published GTFS agency_lang. Blank or a value with whitespace stays absent. */
fun publishedAgencyLang(raw: String?): String? {
    val value = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    if (value.any { it.isWhitespace() }) return null
    return value
}

/** Published GTFS trip short name. Blank or missing stays absent. */
fun publishedTripShortName(raw: String?): String? = raw?.trim()?.takeIf { it.isNotEmpty() }

/** Published GTFS block id. Blank or missing stays absent. */
fun publishedBlockId(raw: String?): String? = raw?.trim()?.takeIf { it.isNotEmpty() }

/** Block label. Blank or missing stays absent. */
fun publishedBlockIdLabel(
    raw: String?,
    copy: ScheduleCopy = ScheduleCopy(),
): String? = publishedBlockId(raw)?.let(copy.blockId)

/** Approximate only when the published GTFS timepoint is 0. Exact, blank, and unknown stay unmarked. */
fun publishedApproximateTimepointLabel(
    timepoint: Int?,
    copy: ScheduleCopy = ScheduleCopy(),
): String? = if (timepoint == 0) copy.timepointApproximate else null


/** Wheelchair label only for published GTFS 1 or 2. Blank, 0, and unknown stay unmarked. */
fun publishedWheelchairLabel(
    value: Int?,
    copy: ScheduleCopy = ScheduleCopy(),
): String? =
    when (value) {
        1 -> copy.wheelchairAccessible
        2 -> copy.wheelchairNotAccessible
        else -> null
    }

/** Bike label only for published GTFS 1 or 2. Blank, 0, and unknown stay unmarked. */
fun publishedBikesLabel(
    value: Int?,
    copy: ScheduleCopy = ScheduleCopy(),
): String? =
    when (value) {
        1 -> copy.bikesAllowed
        2 -> copy.bikesNotAllowed
        else -> null
    }

fun nearbyWheelchairLabel(
    stop: NearbyStop,
    copy: ScheduleCopy = ScheduleCopy(),
): String? = publishedWheelchairLabel(stop.nextDeparture?.wheelchairAccessible, copy)

/** Calendar exception label only for published GTFS 1 or 2. Other values stay unmarked. */
fun publishedServiceExceptionLabel(
    value: Int?,
    copy: ScheduleCopy = ScheduleCopy(),
): String? =
    when (value) {
        1 -> copy.serviceAdded
        2 -> copy.serviceRemoved
        else -> null
    }

/** Arrival time only when it is published and differs from the departure time. */
fun publishedDistinctArrival(
    arrivalTime: String?,
    departureTime: String?,
): String? {
    val arrival = arrivalTime?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val departure = departureTime?.trim().orEmpty()
    if (departure.isNotEmpty() && arrival == departure) return null
    if (departure.isEmpty()) return null
    return arrival
}

/** Planned instant only when the published GTFS clock is on or after 24:00. */
fun publishedOvernightPlanned(
    clock: String?,
    plannedAt: String?,
): String? {
    val published = clock?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val hour = published.substringBefore(":").toIntOrNull() ?: return null
    if (hour < 24) return null
    return plannedAt?.trim()?.takeIf { it.isNotEmpty() }
}

/** Schedule planned instant only when it is published and differs from the itinerary time. */
fun publishedDistinctPlanned(
    plannedAt: String?,
    itineraryTime: String?,
): String? {
    val planned = plannedAt?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val itinerary = itineraryTime?.trim().orEmpty()
    if (itinerary.isNotEmpty() && planned == itinerary) return null
    return planned
}

/** Published calendar weekday names. Unknown tokens stay unmarked. */
fun publishedServiceDayNames(days: List<String>?): String? {
    val known =
        listOf(
            "monday" to "Monday",
            "tuesday" to "Tuesday",
            "wednesday" to "Wednesday",
            "thursday" to "Thursday",
            "friday" to "Friday",
            "saturday" to "Saturday",
            "sunday" to "Sunday",
        )
    val present = days.orEmpty().map { it.trim().lowercase() }.toSet()
    val names = known.mapNotNull { (token, label) -> label.takeIf { token in present } }
    return names.takeIf { it.isNotEmpty() }?.joinToString(", ")
}

/** Published exception dates, blank values dropped. Missing stays unmarked. */
fun publishedServiceDateList(dates: List<String>?): String? {
    val values = dates.orEmpty().map { it.trim() }.filter { it.isNotEmpty() }
    return values.takeIf { it.isNotEmpty() }?.joinToString(", ")
}

/** Service dates only when both published dates are present. */
fun publishedServiceDates(
    start: String?,
    end: String?,
): Pair<String, String>? {
    val from = start?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val to = end?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    return from to to
}

fun nearbyServiceExceptionLabel(
    stop: NearbyStop,
    copy: ScheduleCopy = ScheduleCopy(),
): String? = publishedServiceExceptionLabel(stop.nextDeparture?.serviceException, copy)

fun nearbyBikesLabel(
    stop: NearbyStop,
    copy: ScheduleCopy = ScheduleCopy(),
): String? = publishedBikesLabel(stop.nextDeparture?.bikesAllowed, copy)

/** Published nearby next-departure block id. Blank or missing stays absent. */
fun nearbyBlockIdLabel(stop: NearbyStop): String? =
    publishedBlockId(stop.nextDeparture?.blockId)

/** Nearby approximate timepoint. Exact or missing stays absent. */
fun nearbyApproximateTimepointLabel(
    stop: NearbyStop,
    copy: ScheduleCopy = ScheduleCopy(),
): String? = publishedApproximateTimepointLabel(stop.nextDeparture?.timepoint, copy)

/** Published stop headsign. Blank or missing stays absent. */
fun publishedStopHeadsignLabel(
    stopHeadsign: String?,
    copy: ScheduleCopy = ScheduleCopy(),
): String? = stopHeadsign?.trim()?.takeIf { it.isNotEmpty() }?.let { copy.stopHeadsign(it) }

/**
 * Restricted GTFS pickup. Regular pickup 0 and missing or unknown values stay absent
 * so a stop sequence does not invent a boarding rule.
 */
fun publishedPickupLabel(
    pickupType: Int?,
    copy: ScheduleCopy = ScheduleCopy(),
): String? =
    when (pickupType) {
        1 -> copy.pickupNone
        2 -> copy.pickupPhone
        3 -> copy.pickupCoordinate
        else -> null
    }

/**
 * Restricted GTFS drop-off. Regular drop-off 0 and missing or unknown values stay absent
 * so a stop sequence does not invent an alighting rule.
 */
fun publishedDropOffLabel(
    dropOffType: Int?,
    copy: ScheduleCopy = ScheduleCopy(),
): String? =
    when (dropOffType) {
        1 -> copy.dropOffNone
        2 -> copy.dropOffPhone
        3 -> copy.dropOffCoordinate
        else -> null
    }

/** Published nearby next-departure trip short name. Blank or missing stays absent. */
fun nearbyTripShortNameLabel(stop: NearbyStop): String? =
    publishedTripShortName(stop.nextDeparture?.tripShortName)

/** Published platform label. Blank or missing platform stays absent. */
fun publishedPlatformLabel(
    platformCode: String?,
    copy: ScheduleCopy = ScheduleCopy(),
): String? = platformCode?.trim()?.takeIf { it.isNotEmpty() }?.let { copy.platform(it) }

/** Published data-origin token. Blank or missing provenance stays absent. */
fun publishedProvenanceLabel(
    provenance: String?,
    copy: ScheduleCopy = ScheduleCopy(),
): String? = provenance?.trim()?.takeIf { it.isNotEmpty() }?.let { copy.provenance(it) }

@Serializable
data class StopDetail(
    val id: String,
    val externalId: String,
    val name: String,
    val stopCode: String? = null,
    val platformCode: String? = null,
    val description: String? = null,
    val lat: Double? = null,
    val lon: Double? = null,
    val locationType: Int = 0,
    val parentStation: String? = null,
    val providerId: String,
    val feedId: String,
    val timeZone: String? = null,
    val translatedStopName: String? = null,
    val snapshotId: String? = null,
    val routes: List<StopRouteHit> = emptyList(),
    val routesTruncated: Boolean = false, // pragma: allowlist secret
)

@Serializable
data class StopRouteHit(
    val id: String,
    val externalId: String? = null,
    val shortName: String? = null,
    val longName: String? = null,
    val routeType: Int,
    val mode: String? = null,
    val timeZone: String? = null,
    val color: String? = null,
    val textColor: String? = null,
    val agencyName: String? = null,
    val agencyUrl: String? = null,
    val agencyLang: String? = null,
    val providerId: String? = null,
    val feedId: String? = null,
)

@Serializable
data class SearchResponse(
    val query: String,
    val stops: List<SearchStopHit> = emptyList(),
    val routes: List<SearchRouteHit> = emptyList(),
    val stopsTruncated: Boolean = false, // pragma: allowlist secret
    val routesTruncated: Boolean = false, // pragma: allowlist secret
)

/**
 * Shared published timezone for a search page.
 * Mixed or missing timezones stay absent so the cache timestamp does not invent one zone.
 */
fun searchCacheTimeZone(response: SearchResponse): String? =
    publishedSearchTimeZone(response.stops.map { it.timeZone } + response.routes.map { it.timeZone })

fun searchCacheTimeZone(stops: List<SearchStopHit>): String? =
    publishedSearchTimeZone(stops.map { it.timeZone })

private fun publishedSearchTimeZone(zones: List<String?>): String? {
    val published = zones.mapNotNull { it?.trim()?.takeIf { zone -> zone.isNotEmpty() } }.distinct()
    return published.singleOrNull()
}

@Serializable
data class SearchStopHit(
    val id: String,
    val name: String,
    val lat: Double? = null,
    val lon: Double? = null,
    val providerId: String,
    val feedId: String,
    val externalId: String? = null,
    val platformCode: String? = null,
    val stopCode: String? = null,
    val timeZone: String? = null,
    val translatedStopName: String? = null,
    val snapshotId: String? = null,
)

@Serializable
data class SearchRouteHit(
    val id: String,
    val shortName: String? = null,
    val longName: String? = null,
    val routeType: Int,
    val providerId: String,
    val feedId: String,
    val externalId: String? = null,
    val mode: String? = null,
    val timeZone: String? = null,
    val color: String? = null,
    val textColor: String? = null,
    val agencyName: String? = null,
    val agencyUrl: String? = null,
    val agencyLang: String? = null,
    val snapshotId: String? = null,
)

@Serializable
data class RouteDetail(
    val id: String,
    val externalId: String,
    val shortName: String? = null,
    val longName: String? = null,
    val description: String? = null,
    val routeType: Int,
    val mode: String? = null,
    val color: String? = null,
    val textColor: String? = null,
    val agencyId: String? = null,
    val agencyName: String? = null,
    val agencyUrl: String? = null,
    val agencyLang: String? = null,
    val providerId: String,
    val feedId: String,
    /** UUID string from the published snapshot. */
    val snapshotId: String,
    val serviceDate: String? = null,
    val timeZone: String? = null,
    val directions: List<RouteDirection> = emptyList(),
    val directionsTruncated: Boolean = false, // pragma: allowlist secret
)

@Serializable
data class RouteDirection(
    val directionId: Int? = null,
    val headsign: String? = null,
    val tripId: String,
    val canonicalTripId: String? = null,
    val shapeId: String? = null,
    val operatesOnServiceDate: Boolean? = null,
    val stops: List<RouteStopCall> = emptyList(),
    val stopsTruncated: Boolean = false, // pragma: allowlist secret
    val shape: List<RouteShapePoint> = emptyList(),
    val shapeTruncated: Boolean = false, // pragma: allowlist secret
    val freshness: String? = null,
    val provenance: String? = null,
    val sourceTimestamp: String? = null,
    val receivedAt: String? = null,
    val realtimeApplied: Boolean? = null,
    val realtimeStaleRejected: Boolean? = null,
    val tripShortName: String? = null,
    val blockId: String? = null,
    val wheelchairAccessible: Int? = null,
    val bikesAllowed: Int? = null,
    val serviceException: Int? = null,
    val serviceDays: List<String>? = null,
    val serviceStartDate: String? = null,
    val serviceEndDate: String? = null,
    val addedServiceDates: List<String>? = null,
    val removedServiceDates: List<String>? = null,
    val serviceExceptionsTruncated: Boolean? = null,
)

@Serializable
data class TripDetail(
    val id: String,
    val externalId: String,
    val routeId: String,
    val routeShortName: String? = null,
    val routeLongName: String? = null,
    val headsign: String? = null,
    val tripShortName: String? = null,
    val directionId: Int? = null,
    val serviceId: String,
    val shapeId: String? = null,
    val providerId: String,
    val feedId: String,
    val snapshotId: String,
    val timeZone: String,
    val serviceDate: String? = null,
    val operatesOnServiceDate: Boolean? = null,
    val routeType: Int? = null,
    val mode: String? = null,
    val freshness: String = "SCHEDULED",
    val provenance: String? = null,
    val sourceTimestamp: String? = null,
    val receivedAt: String? = null,
    val realtimeApplied: Boolean = false, // pragma: allowlist secret
    val realtimeStaleRejected: Boolean = false, // pragma: allowlist secret
    val color: String? = null,
    val textColor: String? = null,
    val agencyId: String? = null,
    val agencyName: String? = null,
    val agencyUrl: String? = null,
    val agencyLang: String? = null,
    val blockId: String? = null,
    val wheelchairAccessible: Int? = null,
    val bikesAllowed: Int? = null,
    val serviceException: Int? = null,
    val serviceDays: List<String>? = null,
    val serviceStartDate: String? = null,
    val serviceEndDate: String? = null,
    val addedServiceDates: List<String>? = null,
    val removedServiceDates: List<String>? = null,
    val serviceExceptionsTruncated: Boolean? = null,
    val stopTimes: List<TripStopTime> = emptyList(),
    val routeExternalId: String? = null,
    val stopTimesTruncated: Boolean = false, // pragma: allowlist secret
    val shape: List<RouteShapePoint> = emptyList(),
    val shapeTruncated: Boolean = false, // pragma: allowlist secret
)

@Serializable
data class TripStopTime(
    val id: String,
    val externalId: String,
    val name: String,
    val lat: Double? = null,
    val lon: Double? = null,
    val stopSequence: Int,
    val arrivalTime: String? = null,
    val arrivalTimeSeconds: Int? = null,
    val departureTime: String? = null,
    val departureTimeSeconds: Int? = null,
    val plannedArrivalAt: String? = null,
    val plannedDepartureAt: String? = null,
    val delaySeconds: Int? = null,
    val freshness: String? = null,
    val provenance: String? = null,
    val estimatedArrivalAt: String? = null,
    val estimatedDepartureAt: String? = null,
    val platformCode: String? = null,
    val stopCode: String? = null,
    val timeZone: String? = null,
    val sourceTimestamp: String? = null,
    val receivedAt: String? = null,
    val stopHeadsign: String? = null,
    val pickupType: Int? = null,
    val dropOffType: Int? = null,
    val timepoint: Int? = null,
    val translatedStopName: String? = null,
)

@Serializable
data class RouteStopCall(
    val id: String,
    val externalId: String,
    val name: String,
    val lat: Double? = null,
    val lon: Double? = null,
    val stopSequence: Int,
    val platformCode: String? = null,
    val stopCode: String? = null,
    val arrivalTime: String? = null,
    val arrivalTimeSeconds: Int? = null,
    val departureTime: String? = null,
    val departureTimeSeconds: Int? = null,
    val plannedArrivalAt: String? = null,
    val plannedDepartureAt: String? = null,
    val timeZone: String? = null,
    val delaySeconds: Int? = null,
    val freshness: String? = null,
    val provenance: String? = null,
    val estimatedArrivalAt: String? = null,
    val estimatedDepartureAt: String? = null,
    val sourceTimestamp: String? = null,
    val receivedAt: String? = null,
    val stopHeadsign: String? = null,
    val pickupType: Int? = null,
    val dropOffType: Int? = null,
    val timepoint: Int? = null,
    val translatedStopName: String? = null,
)

@Serializable
data class RouteShapePoint(
    val lat: Double,
    val lon: Double,
    val sequence: Int,
    val shapeDistTraveled: Double? = null,
)

/** Published GTFS shape distance. Missing, negative, or non-finite stays absent. */
fun publishedShapeDistance(value: Double?): Double? =
    value?.takeIf { it.isFinite() && it >= 0.0 }

/** Display text for a published shape distance. The feed unit is left unspecified. */
fun publishedShapeDistanceText(value: Double?): String? {
    val published = publishedShapeDistance(value) ?: return null
    val whole = published.toLong()
    return if (published == whole.toDouble()) whole.toString() else published.toString()
}

@Serializable
data class StopDeparturesResponse(
    val stopId: String,
    val stopName: String,
    /** ISO local date (yyyy-MM-dd) in the agency timezone. */
    val serviceDate: String,
    val timeZone: String? = null,
    val freshness: String,
    val departures: List<ScheduledDeparture> = emptyList(),
    val sourceTimestamp: String? = null,
    val receivedAt: String? = null,
    val platformCode: String? = null,
    val stopCode: String? = null,
    val translatedStopName: String? = null,
    val externalId: String? = null,
    val snapshotId: String? = null,
    val providerId: String? = null,
    val feedId: String? = null,
)

@Serializable
data class ScheduledDeparture(
    val tripId: String,
    val routeId: String,
    val routeShortName: String? = null,
    val routeLongName: String? = null,
    val headsign: String? = null,
    /** GTFS wall-clock time; may be beyond 24:00 (e.g. 25:15:00). */
    val departureTime: String,
    val departureTimeSeconds: Int,
    val arrivalTime: String? = null,
    val arrivalTimeSeconds: Int? = null,
    val stopSequence: Int,
    val serviceId: String,
    val freshness: String = "SCHEDULED",
    val delaySeconds: Int? = null,
    val scheduledDepartureTime: String? = null,
    val scheduledDepartureTimeSeconds: Int? = null,
    val provenance: String? = null,
    val plannedDepartureAt: String? = null,
    val estimatedDepartureAt: String? = null,
    val mode: String? = null,
    /** GTFS service date for this row. Null on older cached boards. */
    val serviceDate: String? = null,
    val stopId: String? = null,
    val stopName: String? = null,
    val platformCode: String? = null,
    val stopCode: String? = null,
    val sourceTimestamp: String? = null,
    val receivedAt: String? = null,
    val timeZone: String? = null,
    val color: String? = null,
    val textColor: String? = null,
    val agencyName: String? = null,
    val agencyUrl: String? = null,
    val agencyLang: String? = null,
    val tripShortName: String? = null,
    val pickupType: Int? = null,
    val dropOffType: Int? = null,
    val stopHeadsign: String? = null,
    val directionId: Int? = null,
    val blockId: String? = null,
    val timepoint: Int? = null,
    val wheelchairAccessible: Int? = null,
    val bikesAllowed: Int? = null,
    val translatedStopName: String? = null,
    val serviceException: Int? = null,
    val serviceDays: List<String>? = null,
    val serviceStartDate: String? = null,
    val serviceEndDate: String? = null,
    val addedServiceDates: List<String>? = null,
    val removedServiceDates: List<String>? = null,
    val serviceExceptionsTruncated: Boolean? = null,
)

@Serializable
data class RouteDeparturesResponse(
    val routeId: String,
    val routeShortName: String? = null,
    val routeLongName: String? = null,
    val serviceDate: String,
    val timeZone: String,
    val freshness: String,
    val departures: List<ScheduledDeparture> = emptyList(),
    val sourceTimestamp: String? = null,
    val receivedAt: String? = null,
    /** Published GTFS route_id. Blank or missing stays null. */
    val externalId: String? = null,
    /** Published snapshot that supplied this timetable. Missing stays null. */
    val snapshotId: String? = null,
    val providerId: String? = null,
    val feedId: String? = null,
)

/** Provenance for a schedule fetch (network vs last-fetched offline cache). */
enum class ScheduleDataSource {
    NETWORK,
    /** Last-fetched offline cache still within the soft TTL. */
    CACHE,
    /**
     * Last-fetched offline cache past the soft TTL but within the hard TTL.
     * Payload is unmodified provider/synthetic data — never invented GPS or ETAs.
     */
    STALE,
}

data class ScheduleFetch<T>(
    val data: T,
    val source: ScheduleDataSource,
    val fetchedAtEpochMs: Long,
)

data class NearbyQuery(
    val lat: Double,
    val lon: Double,
    val radiusM: Int = DEFAULT_RADIUS_M,
    val limit: Int = 50,
) {
    companion object {
        /** Shared nearby search radius for Android and iOS. The API default remains 500 m. */
        const val DEFAULT_RADIUS_M = 2000
    }
}

data class DeparturesQuery(
    val providerId: String,
    val feedId: String,
    val externalId: String,
    val serviceDate: String? = null,
    val afterSeconds: Int? = null,
    val limit: Int = DEFAULT_LIMIT,
    val offset: Int = 0,
) {
    val cacheKey: String
        get() =
            listOf(
                providerId,
                feedId,
                externalId,
                serviceDate.orEmpty(),
                afterSeconds?.toString().orEmpty(),
                limit.toString(),
                offset.toString(),
            ).joinToString("|")

    companion object {
        /** Mobile departure boards request the API page maximum. */
        const val DEFAULT_LIMIT = 200
        const val MAX_TIMETABLE_ROWS = 2000
    }
}

/**
 * Current-day boards show remaining departures only.
 * A board for another service date stays a full-day timetable.
 * GTFS seconds beyond 24:00 stay comparable to the agency local clock.
 */
fun remainingDepartures(
    departures: List<ScheduledDeparture>,
    boardServiceDate: String,
    currentServiceDate: String,
    afterSeconds: Int,
): List<ScheduledDeparture> {
    if (boardServiceDate != currentServiceDate) return departures
    val previousServiceDate = previousIsoDate(currentServiceDate)
    return departures.filter { departure ->
        val rowDate = departure.serviceDate ?: boardServiceDate
        when (rowDate) {
            currentServiceDate -> departure.departureTimeSeconds >= afterSeconds
            previousServiceDate -> departure.departureTimeSeconds >= 86_400 + afterSeconds
            else -> true
        }
    }
}

private fun previousIsoDate(isoDate: String): String? {
    val parts = isoDate.split("-")
    if (parts.size != 3) return null
    val year = parts[0].toIntOrNull() ?: return null
    val month = parts[1].toIntOrNull() ?: return null
    val day = parts[2].toIntOrNull() ?: return null
    val previous = previousCivilDate(year, month, day)
    return previous.first.toString().padStart(4, '0') + "-" +
        previous.second.toString().padStart(2, '0') + "-" +
        previous.third.toString().padStart(2, '0')
}

private fun previousCivilDate(
    year: Int,
    month: Int,
    day: Int,
): Triple<Int, Int, Int> {
    if (day > 1) return Triple(year, month, day - 1)
    if (month > 1) {
        val previousMonth = month - 1
        return Triple(year, previousMonth, daysInMonth(year, previousMonth))
    }
    return Triple(year - 1, 12, 31)
}

private fun daysInMonth(
    year: Int,
    month: Int,
): Int =
    when (month) {
        1, 3, 5, 7, 8, 10, 12 -> 31
        4, 6, 9, 11 -> 30
        2 -> if (year % 4 == 0 && (year % 100 != 0 || year % 400 == 0)) 29 else 28
        else -> 30
    }

/**
 * Freshness for the rows still shown on a remaining-departure board.
 * A stale source stays stale unless a remaining row is live. Cancellation
 * applies only when every remaining row is cancelled.
 */
fun remainingBoardFreshness(
    sourceFreshness: String,
    remaining: List<ScheduledDeparture>,
): String {
    if (remaining.isEmpty()) return sourceFreshness
    if (remaining.all { it.freshness.equals("CANCELLED", ignoreCase = true) }) return "CANCELLED"
    if (sourceFreshness.equals("STALE", ignoreCase = true) &&
        remaining.none { it.freshness.equals("LIVE_OPERATOR", ignoreCase = true) }
    ) {
        return "STALE"
    }
    if (remaining.any { it.freshness.equals("LIVE_OPERATOR", ignoreCase = true) }) return "LIVE_OPERATOR"
    return "SCHEDULED"
}

/**
 * Next remaining departure for a saved stop.
 * Current boards keep the remaining-departure filter. A missing fetch is never invented.
 */
data class FavouriteStopBoard(
    val loading: Boolean = false, // pragma: allowlist secret
    val unavailable: Boolean = false, // pragma: allowlist secret
    val next: ScheduledDeparture? = null,
    val fromCache: Boolean = false, // pragma: allowlist secret
    val scheduleCacheStale: Boolean = false, // pragma: allowlist secret
    val fetchedAtEpochMs: Long = 0L,
    val timeZone: String? = null,
    val platformCode: String? = null,
    val stopCode: String? = null,
    val translatedStopName: String? = null,
)

/** Published favourite-board timezone. Blank or missing stays absent. */
fun favouriteTimeZoneLabel(board: FavouriteStopBoard): String? =
    board.timeZone?.trim()?.takeIf { it.isNotEmpty() }

/** Published favourite next-departure block id. Blank or missing stays absent. */
fun favouriteBlockIdLabel(board: FavouriteStopBoard): String? =
    publishedBlockId(board.next?.blockId)

/** Favourite approximate timepoint. Exact or missing stays absent. */
fun favouriteApproximateTimepointLabel(
    board: FavouriteStopBoard,
    copy: ScheduleCopy = ScheduleCopy(),
): String? = publishedApproximateTimepointLabel(board.next?.timepoint, copy)

/**
 * Next remaining departure for a saved route.
 * The route timetable keeps the full day, so the current agency date drops rows already past.
 */
fun favouriteRouteBoard(
    fetch: ScheduleFetch<RouteDeparturesResponse>,
    currentServiceDate: String,
    afterSeconds: Int,
): FavouriteStopBoard {
    val remaining =
        remainingDepartures(
            departures = fetch.data.departures,
            boardServiceDate = fetch.data.serviceDate,
            currentServiceDate = currentServiceDate,
            afterSeconds = afterSeconds,
        )
    return FavouriteStopBoard(
        next = remaining.firstOrNull(),
        fromCache = fetch.source == ScheduleDataSource.CACHE,
        scheduleCacheStale = fetch.source == ScheduleDataSource.STALE,
        fetchedAtEpochMs = fetch.fetchedAtEpochMs,
        timeZone = fetch.data.timeZone,
        platformCode = remaining.firstOrNull()?.platformCode,
        stopCode = remaining.firstOrNull()?.stopCode,
        translatedStopName = remaining.firstOrNull()?.translatedStopName,
    )
}

fun favouriteStopBoard(
    fetch: ScheduleFetch<StopDeparturesResponse>,
    currentServiceDate: String,
    afterSeconds: Int,
): FavouriteStopBoard {
    val remaining =
        remainingDepartures(
            departures = fetch.data.departures,
            boardServiceDate = fetch.data.serviceDate,
            currentServiceDate = currentServiceDate,
            afterSeconds = afterSeconds,
        )
    return FavouriteStopBoard(
        next = remaining.firstOrNull(),
        fromCache = fetch.source == ScheduleDataSource.CACHE,
        scheduleCacheStale = fetch.source == ScheduleDataSource.STALE,
        fetchedAtEpochMs = fetch.fetchedAtEpochMs,
        timeZone = fetch.data.timeZone,
        platformCode = remaining.firstOrNull()?.platformCode ?: fetch.data.platformCode,
        stopCode = remaining.firstOrNull()?.stopCode ?: fetch.data.stopCode,
        translatedStopName = fetch.data.translatedStopName,
    )
}
