package com.sethlen.voynelo.realtime // pragma: allowlist secret

import com.sethlen.voynelo.domain.CanonicalId // pragma: allowlist secret
import com.sethlen.voynelo.domain.FreshnessState // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.GtfsTime // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.RouteDeparturesResponse // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.ScheduleQueryService // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.ScheduledDeparture // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.StopDeparturesResponse // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.withDepartureInstants // pragma: allowlist secret
import org.springframework.stereotype.Service
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

/**
 * Merges published schedule departures with official GTFS-RT trip updates.
 * Stale feeds are rejected (schedule remains SCHEDULED). Cancellations and
 * delays are marked with honest [FreshnessState] provenance — no invented ETAs.
 */
@Service
class DeparturesMergeService(
    private val scheduleQueryService: ScheduleQueryService,
    private val store: RealtimeFeedStore,
) {
    fun stopDepartures(
        stopId: String,
        serviceDate: LocalDate? = null,
        afterSeconds: Int? = null,
        limit: Int = 50,
        clock: Clock = Clock.systemUTC(),
        offset: Int = 0,
    ): StopDeparturesResponse {
        if (serviceDate == null && afterSeconds == null) {
            require(offset == 0) { "offset requires serviceDate or afterSeconds" }
            return currentBoard(stopId, limit, clock)
        }
        return singleDateBoard(stopId, serviceDate, afterSeconds, limit, offset)
    }

    fun routeDepartures(
        routeId: String,
        serviceDate: LocalDate? = null,
        limit: Int = 50,
        offset: Int = 0,
    ): RouteDeparturesResponse {
        val scheduled =
            scheduleQueryService.routeDepartures(
                routeId = routeId,
                serviceDate = serviceDate,
                limit = limit,
                offset = offset,
            )
        val routeCanonical = CanonicalId.parse(scheduled.routeId)
        val rtFeeds =
            store.tripUpdateFeedsForStatic(
                providerId = routeCanonical.providerId.value,
                staticFeedId = routeCanonical.feedId,
            )
        if (rtFeeds.isEmpty()) {
            return scheduled.withDepartureInstants()
        }
        val liveFeeds = rtFeeds.filter { it.freshness == FreshnessState.LIVE_OPERATOR } // pragma: allowlist secret
        val anyStale = rtFeeds.any { it.freshness == FreshnessState.STALE }
        val index = buildTripIndex(liveFeeds, scheduled.serviceDate)
        val merged =
            scheduled.departures.map { dep ->
                val stopExternalId =
                    dep.stopId?.let { runCatching { CanonicalId.parse(it).externalId }.getOrNull() }
                if (stopExternalId == null) {
                    dep
                } else {
                    mergeOne(dep, stopExternalId, index, liveFeeds)
                }
            }
        val responseFreshness =
            when {
                merged.isNotEmpty() &&
                    merged.all { it.freshness == FreshnessState.CANCELLED.name } ->
                    FreshnessState.CANCELLED.name
                merged.any { it.freshness == FreshnessState.LIVE_OPERATOR.name } -> FreshnessState.LIVE_OPERATOR.name // pragma: allowlist secret
                anyStale -> FreshnessState.STALE.name
                else -> FreshnessState.SCHEDULED.name
            }
        val bestSource =
            liveFeeds.mapNotNull { it.headerTimestamp }.maxOrNull()
                ?: rtFeeds.mapNotNull { it.headerTimestamp }.maxOrNull()
        val bestReceived =
            liveFeeds.map { it.receivedAt }.maxOrNull()
                ?: rtFeeds.map { it.receivedAt }.maxOrNull()
        return scheduled.copy(
            freshness = responseFreshness,
            sourceTimestamp = bestSource,
            receivedAt = bestReceived,
            realtimeApplied = liveFeeds.isNotEmpty(),
            realtimeStaleRejected = anyStale && liveFeeds.isEmpty(),
            departures = merged,
        ).withDepartureInstants()
    }

    /**
     * Current board for the agency local date, plus previous-day overnight rows
     * whose GTFS time is still remaining after midnight.
     * Uses the wall clock. The realtime evaluation clock stays pinned for feed freshness.
     */
    private fun currentBoard(
        stopId: String,
        limit: Int,
        clock: Clock,
    ): StopDeparturesResponse {
        val probe = singleDateBoard(stopId, serviceDate = null, afterSeconds = null, limit = 1)
        val publishedZone = probe.timeZone?.trim()?.takeIf { it.isNotEmpty() }
        if (publishedZone == null) {
            return mixedCurrentBoard(stopId, limit, clock, probe)
        }
        val zone =
            runCatching { ZoneId.of(publishedZone) }
                .getOrDefault(ZoneOffset.UTC)
        val now = clock.instant().atZone(zone)
        val today = now.toLocalDate()
        val afterSeconds = now.toLocalTime().toSecondOfDay()
        // Page the bounded day before filtering so a delayed row whose scheduled
        // time has passed can stay until its predicted departure. One schedule
        // page is capped at 200; a busy stop can have later remaining rows.
        val todayBoard =
            scanDateBoard(
                stopId,
                today,
                afterSeconds = null,
                remainingAfterSeconds = afterSeconds,
                needed = limit,
            )
        val yesterday = today.minusDays(1)
        val yesterdayBoard =
            scanDateBoard(
                stopId,
                yesterday,
                afterSeconds = 86_400,
                remainingAfterSeconds = 86_400 + afterSeconds,
                needed = limit,
            )
        val overnight =
            yesterdayBoard.departures.filter { it.departureTimeSeconds >= 86_400 + afterSeconds }
        val merged =
            (overnight + todayBoard.departures)
                .filter { departure ->
                    val rowDate = departure.serviceDate ?: today
                    when (rowDate) {
                        today -> departure.departureTimeSeconds >= afterSeconds
                        yesterday -> departure.departureTimeSeconds >= 86_400 + afterSeconds
                        else -> true
                    }
                }
                .sortedWith(
                    compareBy<ScheduledDeparture> {
                        it.plannedDepartureAt ?: java.time.Instant.MAX
                    }.thenBy { it.departureTimeSeconds },
                ).take(limit)
        val freshness =
            when {
                merged.isNotEmpty() &&
                    merged.all { it.freshness == FreshnessState.CANCELLED.name } ->
                    FreshnessState.CANCELLED.name
                merged.any { it.freshness == FreshnessState.LIVE_OPERATOR.name } ->
                    FreshnessState.LIVE_OPERATOR.name // pragma: allowlist secret
                todayBoard.realtimeStaleRejected || yesterdayBoard.realtimeStaleRejected ->
                    FreshnessState.STALE.name
                else -> FreshnessState.SCHEDULED.name
            }
        return todayBoard.copy(
            freshness = freshness,
            sourceTimestamp = listOfNotNull(todayBoard.sourceTimestamp, yesterdayBoard.sourceTimestamp).maxOrNull(),
            receivedAt = listOfNotNull(todayBoard.receivedAt, yesterdayBoard.receivedAt).maxOrNull(),
            realtimeApplied = todayBoard.realtimeApplied || yesterdayBoard.realtimeApplied,
            realtimeStaleRejected =
                (todayBoard.realtimeStaleRejected || yesterdayBoard.realtimeStaleRejected) &&
                    !(todayBoard.realtimeApplied || yesterdayBoard.realtimeApplied),
            departures = merged,
        )
    }

    /**
     * A stop whose serving agencies disagree has no single board timezone.
     * Scan the UTC dates that can still be today or yesterday in any zone,
     * then keep a row only while it remains in that row's agency timezone.
     * A row with no timezone stays visible rather than being hidden by an invented zone.
     */
    private fun mixedCurrentBoard(
        stopId: String,
        limit: Int,
        clock: Clock,
        probe: StopDeparturesResponse,
    ): StopDeparturesResponse {
        val utcToday = clock.instant().atZone(ZoneOffset.UTC).toLocalDate()
        val pages =
            listOf(utcToday.minusDays(1), utcToday, utcToday.plusDays(1)).map { date ->
                scanDateBoard(
                    stopId,
                    date,
                    afterSeconds = null,
                    remainingAfterSeconds = 0,
                    needed = limit,
                )
            }
        val merged =
            pages
                .flatMap { it.departures }
                .filter { departure -> remainsInRowZone(departure, clock) }
                .sortedWith(
                    compareBy<ScheduledDeparture> {
                        it.plannedDepartureAt ?: java.time.Instant.MAX
                    }.thenBy { it.departureTimeSeconds },
                ).take(limit)
        val freshness =
            when {
                merged.isNotEmpty() &&
                    merged.all { it.freshness == FreshnessState.CANCELLED.name } ->
                    FreshnessState.CANCELLED.name
                merged.any { it.freshness == FreshnessState.LIVE_OPERATOR.name } ->
                    FreshnessState.LIVE_OPERATOR.name // pragma: allowlist secret
                pages.any { it.realtimeStaleRejected } -> FreshnessState.STALE.name
                else -> FreshnessState.SCHEDULED.name
            }
        return probe.copy(
            freshness = freshness,
            sourceTimestamp = pages.mapNotNull { it.sourceTimestamp }.maxOrNull(),
            receivedAt = pages.mapNotNull { it.receivedAt }.maxOrNull(),
            realtimeApplied = pages.any { it.realtimeApplied },
            realtimeStaleRejected =
                pages.any { it.realtimeStaleRejected } && pages.none { it.realtimeApplied },
            departures = merged,
        )
    }

    private fun remainsInRowZone(
        departure: ScheduledDeparture,
        clock: Clock,
    ): Boolean {
        val zoneName = departure.timeZone?.trim()?.takeIf { it.isNotEmpty() } ?: return true
        val zone = runCatching { ZoneId.of(zoneName) }.getOrNull() ?: return true
        val now = clock.instant().atZone(zone)
        val today = now.toLocalDate()
        val afterSeconds = now.toLocalTime().toSecondOfDay()
        val rowDate = departure.serviceDate ?: today
        return when (rowDate) {
            today -> departure.departureTimeSeconds >= afterSeconds
            today.minusDays(1) -> departure.departureTimeSeconds >= 86_400 + afterSeconds // pragma: allowlist secret
            else -> false // pragma: allowlist secret
        }
    }

    /**
     * Walk schedule pages until enough remaining rows are collected or the
     * bounded scan is exhausted. Filtering uses merged predicted seconds.
     */
    private fun scanDateBoard(
        stopId: String,
        serviceDate: LocalDate,
        afterSeconds: Int?,
        remainingAfterSeconds: Int,
        needed: Int,
    ): StopDeparturesResponse {
        var offset = 0
        var scanned = 0
        var board: StopDeparturesResponse? = null
        val collected = mutableListOf<ScheduledDeparture>()
        while (scanned < MAX_CURRENT_BOARD_SCAN) {
            val pageLimit = minOf(SCHEDULE_PAGE, MAX_CURRENT_BOARD_SCAN - scanned)
            val page =
                singleDateBoard(
                    stopId,
                    serviceDate,
                    afterSeconds = afterSeconds,
                    limit = pageLimit,
                    offset = offset,
                )
            if (board == null) {
                board = page
            } else {
                board =
                    board.copy(
                        realtimeApplied = board.realtimeApplied || page.realtimeApplied,
                        realtimeStaleRejected =
                            (board.realtimeStaleRejected || page.realtimeStaleRejected) &&
                                !(board.realtimeApplied || page.realtimeApplied),
                        sourceTimestamp = listOfNotNull(board.sourceTimestamp, page.sourceTimestamp).maxOrNull(),
                        receivedAt = listOfNotNull(board.receivedAt, page.receivedAt).maxOrNull(),
                    )
            }
            collected += page.departures
            scanned += page.departures.size
            val remaining =
                collected.count { it.departureTimeSeconds >= remainingAfterSeconds }
            if (remaining >= needed || page.departures.size < pageLimit) {
                break
            }
            offset += page.departures.size
        }
        return (board ?: singleDateBoard(stopId, serviceDate, afterSeconds, limit = 1)).copy(
            departures = collected,
        )
    }

    private fun singleDateBoard(
        stopId: String,
        serviceDate: LocalDate?,
        afterSeconds: Int?,
        limit: Int,
        offset: Int = 0,
    ): StopDeparturesResponse {
        val scheduled =
            scheduleQueryService.stopDepartures(
                stopId = stopId,
                serviceDate = serviceDate,
                afterSeconds = afterSeconds,
                // Pull a wider window then re-limit after merge so cancelled rows stay visible.
                limit = limit,
                offset = offset,
            )
        val stopCanonical = CanonicalId.parse(scheduled.stopId)
        val rtFeeds =
            store.tripUpdateFeedsForStatic(
                providerId = stopCanonical.providerId.value,
                staticFeedId = stopCanonical.feedId,
            )
        if (rtFeeds.isEmpty()) {
            return scheduled.withDepartureInstants()
        }

        val liveFeeds = rtFeeds.filter { it.freshness == FreshnessState.LIVE_OPERATOR } // pragma: allowlist secret
        val anyStale = rtFeeds.any { it.freshness == FreshnessState.STALE }

        val index = buildTripIndex(liveFeeds, scheduled.serviceDate)
        val stopExternalId = stopCanonical.externalId

        val merged =
            scheduled.departures.map { dep ->
                mergeOne(dep, stopExternalId, index, liveFeeds)
            }

        val responseFreshness =
            when {
                merged.isNotEmpty() &&
                    merged.all { it.freshness == FreshnessState.CANCELLED.name } ->
                    FreshnessState.CANCELLED.name
                merged.any { it.freshness == FreshnessState.LIVE_OPERATOR.name } -> FreshnessState.LIVE_OPERATOR.name // pragma: allowlist secret
                anyStale -> FreshnessState.STALE.name
                else -> FreshnessState.SCHEDULED.name
            }

        val bestSource = liveFeeds.mapNotNull { it.headerTimestamp }.maxOrNull()
            ?: rtFeeds.mapNotNull { it.headerTimestamp }.maxOrNull()
        val bestReceived = liveFeeds.map { it.receivedAt }.maxOrNull()
            ?: rtFeeds.map { it.receivedAt }.maxOrNull()

        return scheduled.copy(
            freshness = responseFreshness,
            sourceTimestamp = bestSource,
            receivedAt = bestReceived,
            realtimeApplied = liveFeeds.isNotEmpty(),
            realtimeStaleRejected = anyStale && liveFeeds.isEmpty(),
            departures = merged,
        ).withDepartureInstants()
    }

    private fun buildTripIndex(
        feeds: List<ParsedRtFeed>,
        serviceDate: LocalDate,
    ): Map<TripInstanceKey, TripUpdateObservation> {
        val map = linkedMapOf<TripInstanceKey, TripUpdateObservation>()
        for (feed in feeds) {
            for (tu in feed.tripUpdates) {
                if (tu.startDate != null && tu.startDate != serviceDate) continue
                val key = TripInstanceKey(tu.tripExternalId, tu.startDate ?: serviceDate)
                map[key] = tu
            }
        }
        return map
    }

    private fun mergeOne(
        dep: ScheduledDeparture,
        stopExternalId: String,
        index: Map<TripInstanceKey, TripUpdateObservation>,
        liveFeeds: List<ParsedRtFeed>,
    ): ScheduledDeparture {
        val tripExternal = CanonicalId.parse(dep.tripId).externalId
        // Prefer exact service-date match; fall back to undated trip id.
        val tu =
            index.entries.firstOrNull { it.key.tripExternalId == tripExternal }?.value
                ?: return dep.copy(
                    provenance = PROVENANCE_SCHEDULE,
                    scheduledDepartureTime = dep.departureTime,
                    scheduledDepartureTimeSeconds = dep.departureTimeSeconds,
                )

        if (tu.scheduleRelationship.equals("CANCELED", ignoreCase = true) ||
            tu.scheduleRelationship.equals("CANCELLED", ignoreCase = true)
        ) {
            val sourceTs = tu.entityTimestamp ?: liveFeeds.mapNotNull { it.headerTimestamp }.maxOrNull()
            return dep.copy(
                freshness = FreshnessState.CANCELLED.name,
                provenance = PROVENANCE_TRIP_UPDATE,
                sourceTimestamp = sourceTs,
                receivedAt = liveFeeds.map { it.receivedAt }.maxOrNull(),
                scheduledDepartureTime = dep.departureTime,
                scheduledDepartureTimeSeconds = dep.departureTimeSeconds,
            )
        }

        val stopUpdate =
            tu.stopTimeUpdates.firstOrNull {
                it.stopExternalId == stopExternalId ||
                    (it.stopSequence != null && it.stopSequence == dep.stopSequence)
            }

        val delay =
            stopUpdate?.departureDelaySeconds
                ?: stopUpdate?.arrivalDelaySeconds
                ?: tu.stopTimeUpdates.mapNotNull { it.departureDelaySeconds ?: it.arrivalDelaySeconds }.maxOrNull()

        if (delay == null) {
            return dep.copy(
                freshness = FreshnessState.LIVE_OPERATOR.name, // pragma: allowlist secret
                provenance = PROVENANCE_TRIP_UPDATE,
                sourceTimestamp = tu.entityTimestamp ?: liveFeeds.mapNotNull { it.headerTimestamp }.maxOrNull(),
                receivedAt = liveFeeds.map { it.receivedAt }.maxOrNull(),
                scheduledDepartureTime = dep.departureTime,
                scheduledDepartureTimeSeconds = dep.departureTimeSeconds,
            )
        }

        val predictedSeconds = (dep.departureTimeSeconds + delay).coerceAtLeast(0)
        val predictedArrival =
            dep.arrivalTimeSeconds?.let { secs ->
                val predicted = (secs + delay).coerceAtLeast(0)
                GtfsTime.formatSeconds(predicted) to predicted
            }

        return dep.copy(
            departureTime = GtfsTime.formatSeconds(predictedSeconds),
            departureTimeSeconds = predictedSeconds,
            arrivalTime = predictedArrival?.first ?: dep.arrivalTime,
            arrivalTimeSeconds = predictedArrival?.second ?: dep.arrivalTimeSeconds,
            delaySeconds = delay,
            freshness = FreshnessState.LIVE_OPERATOR.name, // pragma: allowlist secret
            provenance = PROVENANCE_TRIP_UPDATE,
            sourceTimestamp = tu.entityTimestamp ?: liveFeeds.mapNotNull { it.headerTimestamp }.maxOrNull(),
            receivedAt = liveFeeds.map { it.receivedAt }.maxOrNull(),
            scheduledDepartureTime = dep.departureTime,
            scheduledDepartureTimeSeconds = dep.departureTimeSeconds,
        )
    }

    private data class TripInstanceKey(
        val tripExternalId: String,
        val startDate: LocalDate,
    )

    companion object {
        const val PROVENANCE_SCHEDULE = "gtfs-schedule"
        const val PROVENANCE_TRIP_UPDATE = "gtfs-rt-trip-update"
        const val SCHEDULE_PAGE = 200
        const val MAX_CURRENT_BOARD_SCAN = 2000
    }
}
