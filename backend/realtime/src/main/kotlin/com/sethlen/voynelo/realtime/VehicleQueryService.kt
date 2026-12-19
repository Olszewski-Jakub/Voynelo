package com.sethlen.voynelo.realtime // pragma: allowlist secret

import com.sethlen.voynelo.domain.CanonicalId // pragma: allowlist secret
import com.sethlen.voynelo.domain.FreshnessState // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.PublishedTripCalendar // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.ScheduleNotFoundException // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.ScheduleQueryService // pragma: allowlist secret
import org.springframework.stereotype.Service

/**
 * Returns vehicle positions that include GPS coordinates only.
 * Entities without a position are omitted — never invent map markers.
 */
@Service
class VehicleQueryService(
    private val store: RealtimeFeedStore,
    private val providerScope: RealtimeProviderScope = RealtimeProviderScope { emptyList() },
    private val tripCalendar: PublishedTripCalendar? = null,
    private val scheduleQueryService: ScheduleQueryService? = null,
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
        var omittedStartDate = 0
        var omittedNotOperating = 0
        val markers =
            if (feed.freshness == FreshnessState.STALE) {
                emptyList()
            } else {
                feed.vehicles.mapNotNull { vehicle ->
                    val pos = vehicle.position ?: return@mapNotNull null
                    when (tripInstanceMatch(providerId, staticFeed, vehicle)) {
                        TripInstanceMatch.START_DATE_MISMATCH -> {
                            omittedStartDate += 1
                            return@mapNotNull null
                        }
                        TripInstanceMatch.NOT_OPERATING -> {
                            omittedNotOperating += 1
                            return@mapNotNull null
                        }
                        TripInstanceMatch.KEEP -> Unit
                    }
                    val tripId =
                        vehicle.tripExternalId?.let {
                            CanonicalId.of(providerId, staticFeed, it).value
                        }
                    val routeId =
                        vehicle.routeExternalId?.let {
                            CanonicalId.of(providerId, staticFeed, it).value
                        }
                    val published = publishedSchedule(providerId, staticFeed, tripId, routeId)
                    VehiclePositionDto(
                        entityId = vehicle.entityId,
                        tripId = tripId,
                        routeId = routeId,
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
                        routeShortName = published.routeShortName,
                        routeLongName = published.routeLongName,
                        mode = published.mode,
                        headsign = published.headsign,
                        timeZone = published.timeZone,
                        provenance = PROVENANCE_VEHICLE_POSITION,
                        color = published.color,
                        textColor = published.textColor,
                        tripShortName = published.tripShortName,
                        agencyName = published.agencyName,
                        agencyUrl = published.agencyUrl,
                        agencyLang = published.agencyLang,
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
                if (omittedStartDate > 0) {
                    add("$omittedStartDate vehicle(s) omitted because start_date does not match the service date.")
                }
                if (omittedNotOperating > 0) {
                    add("$omittedNotOperating vehicle(s) omitted because the trip does not operate on the service date.")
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

    fun positionsInBbox(
        bboxRaw: String?,
        routeId: String? = null,
    ): BboxVehiclePositionsResponse {
        val bbox = GeoBbox.parse(bboxRaw)
        val feeds = scopedVehicleFeeds()
        if (feeds.isEmpty()) {
            return BboxVehiclePositionsResponse(
                bbox = bbox.asQueryValue(),
                freshness = FreshnessState.UNKNOWN.name,
                vehicles = emptyList(),
                feeds = emptyList(),
                notes =
                    listOf(
                        "No GTFS-RT vehicle-positions feed loaded.",
                        "Live NTA polling is disabled; synthetic local packs only.",
                        "Missing GPS means no vehicle marker.",
                    ),
            )
        }

        val routeFilter = routeId?.trim()?.takeIf { it.isNotEmpty() }
        val markers = mutableListOf<BboxVehiclePositionDto>()
        var omittedWithoutGps = 0
        var omittedOutsideBbox = 0
        var omittedStale = 0
        var omittedStartDate = 0
        var omittedNotOperating = 0
        for (feed in feeds) {
            if (feed.freshness == FreshnessState.STALE) {
                omittedStale += 1
                continue
            }
            val staticFeed = feed.staticFeedRef ?: "schedules"
            for (vehicle in feed.vehicles) {
                val pos = vehicle.position
                if (pos == null) {
                    omittedWithoutGps += 1
                    continue
                }
                if (!bbox.contains(pos.latitude, pos.longitude)) {
                    omittedOutsideBbox += 1
                    continue
                }
                when (tripInstanceMatch(feed.providerId, staticFeed, vehicle)) {
                    TripInstanceMatch.START_DATE_MISMATCH -> {
                        omittedStartDate += 1
                        continue
                    }
                    TripInstanceMatch.NOT_OPERATING -> {
                        omittedNotOperating += 1
                        continue
                    }
                    TripInstanceMatch.KEEP -> Unit
                }
                val canonicalRoute =
                    vehicle.routeExternalId?.let {
                        CanonicalId.of(feed.providerId, staticFeed, it).value
                    }
                if (routeFilter != null && !idMatches(routeFilter, canonicalRoute, vehicle.routeExternalId)) {
                    continue
                }
                val tripId =
                    vehicle.tripExternalId?.let {
                        CanonicalId.of(feed.providerId, staticFeed, it).value
                    }
                val published = publishedSchedule(feed.providerId, staticFeed, tripId, canonicalRoute)
                markers +=
                    BboxVehiclePositionDto(
                        providerId = feed.providerId,
                        feedId = feed.feedId,
                        entityId = vehicle.entityId,
                        tripId = tripId,
                        routeId = canonicalRoute,
                        vehicleId = vehicle.vehicleId,
                        vehicleLabel = vehicle.vehicleLabel,
                        lat = pos.latitude,
                        lon = pos.longitude,
                        bearing = vehicle.bearing,
                        currentStopSequence = vehicle.currentStopSequence,
                        stopId =
                            vehicle.stopExternalId?.let {
                                CanonicalId.of(feed.providerId, staticFeed, it).value
                            },
                        currentStatus = vehicle.currentStatus,
                        freshness = feed.freshness.name,
                        sourceTimestamp = vehicle.entityTimestamp ?: feed.headerTimestamp,
                        routeShortName = published.routeShortName,
                        routeLongName = published.routeLongName,
                        mode = published.mode,
                        headsign = published.headsign,
                        timeZone = published.timeZone,
                        provenance = PROVENANCE_VEHICLE_POSITION,
                        color = published.color,
                        textColor = published.textColor,
                        tripShortName = published.tripShortName,
                        agencyName = published.agencyName,
                        agencyUrl = published.agencyUrl,
                        agencyLang = published.agencyLang,
                    )
            }
        }

        val truncated = markers.size > MAX_BBOX_VEHICLES
        val bounded = markers.take(MAX_BBOX_VEHICLES)
        val notes =
            buildList {
                add("Positions come from trusted local GTFS-RT protobuf only; live coverage is not claimed.")
                add("bbox uses lat/lon order: minLat,minLon,maxLat,maxLon.")
                if (omittedStale > 0) {
                    add("$omittedStale vehicle feed(s) marked STALE; those markers were withheld.")
                }
                if (omittedWithoutGps > 0) {
                    add("$omittedWithoutGps vehicle entit(y/ies) omitted because GPS position was absent.")
                }
                if (omittedOutsideBbox > 0) {
                    add("$omittedOutsideBbox GPS vehicle(s) omitted because they were outside the bbox.")
                }
                if (omittedStartDate > 0) {
                    add("$omittedStartDate vehicle(s) omitted because start_date does not match the service date.")
                }
                if (omittedNotOperating > 0) {
                    add("$omittedNotOperating vehicle(s) omitted because the trip does not operate on the service date.")
                }
                if (truncated) {
                    add("Vehicle list truncated at $MAX_BBOX_VEHICLES markers.")
                }
            }
        return BboxVehiclePositionsResponse(
            bbox = bbox.asQueryValue(),
            freshness = aggregateQueryFreshness(feeds),
            vehicles = bounded,
            feeds = feeds.map { it.toSummary() },
            truncated = truncated,
            notes = notes,
        )
    }

    private fun publishedSchedule(
        providerId: String,
        staticFeed: String,
        tripId: String?,
        routeId: String?,
    ): PublishedVehicleSchedule {
        val schedule = scheduleQueryService ?: return PublishedVehicleSchedule()
        val serviceDate = tripCalendar?.currentServiceDate(providerId, staticFeed)
        if (tripId != null) {
            val trip =
                try {
                    schedule.tripById(tripId, serviceDate)
                } catch (_: ScheduleNotFoundException) {
                    null
                }
            if (trip != null) {
                return PublishedVehicleSchedule(
                    routeShortName = trip.routeShortName.publishedText(),
                    routeLongName = trip.routeLongName.publishedText(),
                    mode = trip.mode.publishedText(),
                    headsign = trip.headsign.publishedText(),
                    timeZone = trip.timeZone.publishedText(),
                    color = trip.color,
                    textColor = trip.textColor,
                    tripShortName = trip.tripShortName.publishedText(),
                    agencyName = trip.agencyName.publishedText(),
                    agencyUrl = trip.agencyUrl,
                    agencyLang = trip.agencyLang,
                )
            }
        }
        if (routeId != null) {
            val route =
                try {
                    schedule.routeById(routeId, serviceDate)
                } catch (_: ScheduleNotFoundException) {
                    null
                }
            if (route != null) {
                return PublishedVehicleSchedule(
                    routeShortName = route.shortName.publishedText(),
                    routeLongName = route.longName.publishedText(),
                    mode = route.mode.publishedText(),
                    timeZone = route.timeZone.publishedText(),
                    color = route.color,
                    textColor = route.textColor,
                    agencyName = route.agencyName.publishedText(),
                    agencyUrl = route.agencyUrl,
                    agencyLang = route.agencyLang,
                )
            }
        }
        return PublishedVehicleSchedule()
    }

    private fun tripInstanceMatch(
        providerId: String,
        staticFeed: String,
        vehicle: VehicleObservation,
    ): TripInstanceMatch {
        val calendar = tripCalendar ?: return TripInstanceMatch.KEEP
        val serviceDate = calendar.currentServiceDate(providerId, staticFeed)
        if (vehicle.startDate != null && vehicle.startDate != serviceDate) {
            return TripInstanceMatch.START_DATE_MISMATCH
        }
        val tripExternalId = vehicle.tripExternalId ?: return TripInstanceMatch.KEEP
        val operates = calendar.tripOperates(providerId, staticFeed, tripExternalId, serviceDate)
        return if (operates == false) { // pragma: allowlist secret
            TripInstanceMatch.NOT_OPERATING
        } else {
            TripInstanceMatch.KEEP
        }
    }

    private fun scopedVehicleFeeds(): List<ParsedRtFeed> {
        val all = store.vehicleFeeds()
        val preferred = providerScope.preferredProviderIds().map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        if (preferred.isEmpty()) return all
        val preferredLoaded = all.filter { it.providerId in preferred }
        return preferredLoaded.ifEmpty { all }
    }

    companion object {
        const val MAX_BBOX_VEHICLES = 200
        const val PROVENANCE_VEHICLE_POSITION = "gtfs-rt-vehicle-position"
    }

    private data class PublishedVehicleSchedule(
        val routeShortName: String? = null,
        val routeLongName: String? = null,
        val mode: String? = null,
        val headsign: String? = null,
        val timeZone: String? = null,
        val color: String? = null,
        val textColor: String? = null,
        val tripShortName: String? = null,
        val agencyName: String? = null,
        val agencyUrl: String? = null,
        val agencyLang: String? = null,
    )

    private enum class TripInstanceMatch {
        KEEP,
        START_DATE_MISMATCH,
        NOT_OPERATING,
    }
}

private fun String?.publishedText(): String? = this?.trim()?.takeIf { it.isNotEmpty() }

internal fun ParsedRtFeed.toSummary(): RealtimeFeedSummary =
    RealtimeFeedSummary(
        providerId = providerId,
        feedId = feedId,
        freshness = freshness.name,
        sourceTimestamp = headerTimestamp,
        receivedAt = receivedAt,
    )

internal fun aggregateQueryFreshness(feeds: List<ParsedRtFeed>): String {
    if (feeds.isEmpty()) return FreshnessState.UNKNOWN.name
    if (feeds.all { it.freshness == FreshnessState.STALE }) return FreshnessState.STALE.name
    if (feeds.any { it.freshness == FreshnessState.LIVE_OPERATOR }) return FreshnessState.LIVE_OPERATOR.name // pragma: allowlist secret
    if (feeds.any { it.freshness == FreshnessState.UNKNOWN }) return FreshnessState.UNKNOWN.name
    return feeds.first().freshness.name
}

internal fun idMatches(
    requested: String,
    canonical: String?,
    external: String?,
): Boolean {
    if (canonical != null && (canonical == requested || canonical.endsWith("/$requested") || canonical.endsWith(requested))) {
        return true
    }
    if (external != null && (external == requested || requested.endsWith("/$external") || requested.endsWith(external))) {
        return true
    }
    return false // pragma: allowlist secret
}
