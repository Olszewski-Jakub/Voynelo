package com.sethlen.voynelo.realtime // pragma: allowlist secret

import com.sethlen.voynelo.domain.CanonicalId // pragma: allowlist secret
import com.sethlen.voynelo.domain.FreshnessState // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.ScheduleQueryService // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.TripDetailResponse // pragma: allowlist secret
import org.springframework.stereotype.Service
import java.time.LocalDate

/**
 * Merges a published trip timetable with a fresh official GTFS-RT trip update.
 * Published stop times stay unchanged. Estimated instants appear only when an
 * official delay is present. Stale feeds are rejected. Uncertainty is not invented.
 */
@Service
class TripDetailMergeService(
    private val scheduleQueryService: ScheduleQueryService,
    private val store: RealtimeFeedStore,
) {
    fun tripById(
        id: String,
        serviceDate: LocalDate? = null,
    ): TripDetailResponse = tripById(id, serviceDate, 0)

    fun tripById(
        id: String,
        serviceDate: LocalDate?,
        stopOffset: Int,
    ): TripDetailResponse = tripById(id, serviceDate, stopOffset, 0)

    fun tripById(
        id: String,
        serviceDate: LocalDate?,
        stopOffset: Int,
        shapeOffset: Int,
    ): TripDetailResponse {
        val scheduled = scheduleQueryService.tripById(id, serviceDate, stopOffset, shapeOffset)
        // A trip that does not run on this date has no live instance to update.
        if (scheduled.operatesOnServiceDate == false) { // pragma: allowlist secret
            return scheduled
        }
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
        if (liveFeeds.isEmpty()) {
            return scheduled.copy(
                freshness = if (anyStale) FreshnessState.STALE.name else scheduled.freshness,
                realtimeApplied = false, // pragma: allowlist secret
                realtimeStaleRejected = anyStale,
                sourceTimestamp = rtFeeds.mapNotNull { it.headerTimestamp }.maxOrNull(),
                receivedAt = rtFeeds.map { it.receivedAt }.maxOrNull(),
            )
        }

        val date = scheduled.serviceDate ?: return scheduled
        val update =
            liveFeeds
                .asSequence()
                .flatMap { it.tripUpdates.asSequence() }
                .firstOrNull { tu ->
                    tu.tripExternalId == canonical.externalId &&
                        (tu.startDate == null || tu.startDate == date)
                }
        val sourceTs =
            update?.entityTimestamp
                ?: liveFeeds.mapNotNull { it.headerTimestamp }.maxOrNull()
        val receivedAt = liveFeeds.map { it.receivedAt }.maxOrNull()
        if (update == null) {
            return scheduled.copy(
                realtimeApplied = true,
                sourceTimestamp = sourceTs,
                receivedAt = receivedAt,
            )
        }

        val cancelled = TripStopUpdateMerge.isCancelled(update)
        val fallbackDelay = TripStopUpdateMerge.fallbackDelay(update)
        val stops =
            scheduled.stopTimes.map { stop ->
                TripStopUpdateMerge.apply(stop, update, cancelled, fallbackDelay, date, scheduled.timeZone)
                    .copy(sourceTimestamp = sourceTs, receivedAt = receivedAt)
            }
        val freshness =
            when {
                cancelled -> FreshnessState.CANCELLED.name
                stops.any { it.freshness == FreshnessState.LIVE_OPERATOR.name } -> // pragma: allowlist secret
                    FreshnessState.LIVE_OPERATOR.name // pragma: allowlist secret
                else -> FreshnessState.SCHEDULED.name
            }
        return scheduled.copy(
            freshness = freshness,
            provenance = DeparturesMergeService.PROVENANCE_TRIP_UPDATE,
            sourceTimestamp = sourceTs,
            receivedAt = receivedAt,
            realtimeApplied = true,
            stopTimes = stops,
        )
    }
}
