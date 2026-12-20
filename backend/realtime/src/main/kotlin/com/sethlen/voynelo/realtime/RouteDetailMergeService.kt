package com.sethlen.voynelo.realtime // pragma: allowlist secret

import com.sethlen.voynelo.domain.CanonicalId // pragma: allowlist secret
import com.sethlen.voynelo.domain.FreshnessState // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.RouteDetailResponse // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.RouteDirection // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.RouteStopCall // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.ScheduleQueryService // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.TripStopTime // pragma: allowlist secret
import org.springframework.stereotype.Service
import java.time.LocalDate

/**
 * Merges published route pattern stops with fresh official GTFS-RT trip updates.
 * Published clocks stay unchanged. A pattern that does not operate that day stays schedule-only.
 * Stale feeds are rejected. Uncertainty is not invented.
 */
@Service
class RouteDetailMergeService(
    private val scheduleQueryService: ScheduleQueryService,
    private val store: RealtimeFeedStore,
) {
    fun routeById(
        id: String,
        serviceDate: LocalDate? = null,
        directionOffset: Int = 0,
        shapeOffset: Int = 0,
        stopOffset: Int = 0,
    ): RouteDetailResponse {
        val scheduled =
            scheduleQueryService.routeById(id, serviceDate, directionOffset, shapeOffset, stopOffset)
        val canonical = CanonicalId.parse(scheduled.id)
        val rtFeeds =
            store.tripUpdateFeedsForStatic(
                providerId = canonical.providerId.value,
                staticFeedId = canonical.feedId,
            )
        if (rtFeeds.isEmpty()) {
            return scheduled
        }

        val liveFeeds = rtFeeds.filter { it.freshness == FreshnessState.LIVE_OPERATOR } // pragma: allowlist secret
        val anyStale = rtFeeds.any { it.freshness == FreshnessState.STALE }
        val headerTs = rtFeeds.mapNotNull { it.headerTimestamp }.maxOrNull()
        val receivedAt = rtFeeds.map { it.receivedAt }.maxOrNull()
        if (liveFeeds.isEmpty()) {
            return scheduled.copy(
                directions =
                    scheduled.directions.map { direction ->
                        if (direction.operatesOnServiceDate?.not() == true) {
                            direction
                        } else {
                            direction.copy(
                                freshness = if (anyStale) FreshnessState.STALE.name else direction.freshness,
                                realtimeStaleRejected = anyStale,
                                sourceTimestamp = headerTs,
                                receivedAt = receivedAt,
                            )
                        }
                    },
            )
        }

        val date = scheduled.serviceDate ?: return scheduled
        val timeZone = scheduled.timeZone ?: "UTC"
        return scheduled.copy(
            directions =
                scheduled.directions.map { direction ->
                    mergeDirection(direction, liveFeeds, date, timeZone, headerTs, receivedAt)
                },
        )
    }

    private fun mergeDirection(
        direction: RouteDirection,
        liveFeeds: List<ParsedRtFeed>,
        date: LocalDate,
        timeZone: String,
        headerTs: java.time.Instant?,
        receivedAt: java.time.Instant?,
    ): RouteDirection {
        if (direction.operatesOnServiceDate?.not() == true) {
            return direction
        }
        val update =
            liveFeeds
                .asSequence()
                .flatMap { it.tripUpdates.asSequence() }
                .firstOrNull { tu ->
                    tu.tripExternalId == direction.tripId &&
                        (tu.startDate == null || tu.startDate == date)
                }
        val sourceTs = update?.entityTimestamp ?: headerTs
        if (update == null) {
            return direction.copy(
                realtimeApplied = true,
                sourceTimestamp = sourceTs,
                receivedAt = receivedAt,
            )
        }
        val cancelled = TripStopUpdateMerge.isCancelled(update)
        val fallbackDelay = TripStopUpdateMerge.fallbackDelay(update)
        val stops =
            direction.stops.map { stop ->
                val merged =
                    TripStopUpdateMerge.apply(
                        stop.toTripStop(),
                        update,
                        cancelled,
                        fallbackDelay,
                        date,
                        stop.timeZone ?: timeZone,
                    )
                stop.fromTripStop(merged).copy(sourceTimestamp = sourceTs, receivedAt = receivedAt)
            }
        val freshness =
            when {
                cancelled -> FreshnessState.CANCELLED.name
                stops.any { it.freshness == FreshnessState.LIVE_OPERATOR.name } -> // pragma: allowlist secret
                    FreshnessState.LIVE_OPERATOR.name // pragma: allowlist secret
                else -> FreshnessState.SCHEDULED.name
            }
        return direction.copy(
            freshness = freshness,
            provenance = DeparturesMergeService.PROVENANCE_TRIP_UPDATE,
            sourceTimestamp = sourceTs,
            receivedAt = receivedAt,
            realtimeApplied = true,
            stops = stops,
        )
    }

    private fun RouteStopCall.toTripStop(): TripStopTime =
        TripStopTime(
            id = id,
            externalId = externalId,
            name = name,
            lat = lat,
            lon = lon,
            stopSequence = stopSequence,
            arrivalTime = arrivalTime,
            arrivalTimeSeconds = arrivalTimeSeconds,
            departureTime = departureTime,
            departureTimeSeconds = departureTimeSeconds,
            plannedArrivalAt = plannedArrivalAt,
            plannedDepartureAt = plannedDepartureAt,
            delaySeconds = delaySeconds,
            freshness = freshness,
            provenance = provenance,
            estimatedArrivalAt = estimatedArrivalAt,
            estimatedDepartureAt = estimatedDepartureAt,
            platformCode = platformCode,
            stopCode = stopCode,
            timeZone = timeZone,
            stopHeadsign = stopHeadsign,
            pickupType = pickupType,
            dropOffType = dropOffType,
            timepoint = timepoint,
            translatedStopName = translatedStopName,
        )

    private fun RouteStopCall.fromTripStop(merged: TripStopTime): RouteStopCall =
        copy(
            delaySeconds = merged.delaySeconds,
            freshness = merged.freshness,
            provenance = merged.provenance,
            estimatedArrivalAt = merged.estimatedArrivalAt,
            estimatedDepartureAt = merged.estimatedDepartureAt,
            sourceTimestamp = merged.sourceTimestamp,
            receivedAt = merged.receivedAt,
        )
}
