package com.sethlen.voynelo.realtime // pragma: allowlist secret

import com.sethlen.voynelo.domain.FreshnessState // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.GtfsServiceInstant // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.TripStopTime // pragma: allowlist secret
import java.time.LocalDate

/**
 * Applies one official trip update to a published stop time.
 * Published clocks stay unchanged. Estimates appear only with official delay evidence.
 */
internal object TripStopUpdateMerge {
    fun apply(
        stop: TripStopTime,
        update: TripUpdateObservation,
        cancelled: Boolean,
        fallbackDelay: Int?,
        serviceDate: LocalDate,
        timeZone: String,
    ): TripStopTime {
        if (cancelled) {
            return stop.copy(
                freshness = FreshnessState.CANCELLED.name,
                provenance = DeparturesMergeService.PROVENANCE_TRIP_UPDATE,
                estimatedArrivalAt = null,
                estimatedDepartureAt = null,
                delaySeconds = null,
            )
        }
        val stopUpdate =
            update.stopTimeUpdates.firstOrNull {
                it.stopExternalId == stop.externalId ||
                    (it.stopSequence != null && it.stopSequence == stop.stopSequence)
            }
        val delay =
            stopUpdate?.departureDelaySeconds
                ?: stopUpdate?.arrivalDelaySeconds
                ?: fallbackDelay
        if (delay == null) {
            return stop.copy(
                freshness = FreshnessState.LIVE_OPERATOR.name, // pragma: allowlist secret
                provenance = DeparturesMergeService.PROVENANCE_TRIP_UPDATE,
            )
        }
        val arrivalDelay = stopUpdate?.arrivalDelaySeconds ?: delay
        val departureDelay = stopUpdate?.departureDelaySeconds ?: delay
        return stop.copy(
            delaySeconds = delay,
            freshness = FreshnessState.LIVE_OPERATOR.name, // pragma: allowlist secret
            provenance = DeparturesMergeService.PROVENANCE_TRIP_UPDATE,
            estimatedArrivalAt =
                stop.arrivalTimeSeconds?.let {
                    GtfsServiceInstant.at(serviceDate, timeZone, (it + arrivalDelay).coerceAtLeast(0))
                },
            estimatedDepartureAt =
                stop.departureTimeSeconds?.let {
                    GtfsServiceInstant.at(serviceDate, timeZone, (it + departureDelay).coerceAtLeast(0))
                },
        )
    }

    fun isCancelled(update: TripUpdateObservation): Boolean =
        update.scheduleRelationship.equals("CANCELED", ignoreCase = true) ||
            update.scheduleRelationship.equals("CANCELLED", ignoreCase = true)

    fun fallbackDelay(update: TripUpdateObservation): Int? =
        update.stopTimeUpdates.mapNotNull { it.departureDelaySeconds ?: it.arrivalDelaySeconds }.maxOrNull()
}
