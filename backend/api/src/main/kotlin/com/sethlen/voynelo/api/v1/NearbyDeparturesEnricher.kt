package com.sethlen.voynelo.api.v1 // pragma: allowlist secret

import com.sethlen.voynelo.ingestion.NearbyNextDeparture // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.NearbyStop // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.NearbyStopsResponse // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.ScheduleNotFoundException // pragma: allowlist secret
import com.sethlen.voynelo.realtime.DeparturesMergeService // pragma: allowlist secret
import org.springframework.stereotype.Component
import java.time.Clock
import java.time.Duration
import java.time.ZoneId
import java.time.ZoneOffset

/**
 * Adds the next remaining departure to each nearby stop.
 * Uses the current remaining board, including previous-day overnight rows and
 * a delayed trip until its predicted departure. Missing boards stay null.
 * The wall clock is used here; the realtime evaluation clock is only for feed freshness.
 */
@Component
class NearbyDeparturesEnricher(
    private val departuresMergeService: DeparturesMergeService,
) {
    fun enrich(response: NearbyStopsResponse): NearbyStopsResponse = enrich(response, Clock.systemUTC())

    fun enrich(
        response: NearbyStopsResponse,
        clock: Clock,
    ): NearbyStopsResponse = response.copy(stops = response.stops.map { withNextDeparture(it, clock) })

    private fun withNextDeparture(
        stop: NearbyStop,
        clock: Clock,
    ): NearbyStop {
        // Use the current remaining board so a delayed trip stays the next
        // departure until its predicted time. Schedule afterSeconds would drop it.
        val board =
            try {
                departuresMergeService.stopDepartures(
                    stopId = stop.id,
                    limit = 5,
                    clock = clock,
                )
            } catch (_: ScheduleNotFoundException) {
                return stop.copy(nextDeparture = null)
            } catch (_: IllegalArgumentException) {
                return stop.copy(nextDeparture = null)
            }
        val next =
            board.departures.firstOrNull()
                ?: return stop.copy(timeZone = board.timeZone ?: stop.timeZone, nextDeparture = null)
        val rowDate = next.serviceDate ?: board.serviceDate
        val rowZoneName = next.timeZone ?: board.timeZone ?: stop.timeZone
        val rowZone =
            runCatching { ZoneId.of(rowZoneName ?: "UTC") }
                .getOrDefault(ZoneOffset.UTC)
        val departAt =
            rowDate
                .atStartOfDay(rowZone)
                .plusSeconds(next.departureTimeSeconds.toLong())
                .toInstant()
        val minutes = Duration.between(clock.instant(), departAt).toMinutes().toInt().coerceAtLeast(0)
        return stop.copy(
            timeZone = board.timeZone ?: stop.timeZone,
            nextDeparture =
                NearbyNextDeparture(
                    tripId = next.tripId,
                    routeId = next.routeId,
                    routeShortName = next.routeShortName,
                    routeLongName = next.routeLongName,
                    headsign = next.headsign,
                    departureTime = next.departureTime,
                    departureTimeSeconds = next.departureTimeSeconds,
                    freshness = next.freshness,
                    serviceDate = rowDate.toString(),
                    timeZone = rowZoneName ?: rowZone.id,
                    minutesUntil = minutes,
                    delaySeconds = next.delaySeconds,
                    provenance = next.provenance,
                    plannedDepartureAt = next.plannedDepartureAt,
                    estimatedDepartureAt = next.estimatedDepartureAt,
                    mode = next.mode,
                    sourceTimestamp = next.sourceTimestamp,
                    receivedAt = next.receivedAt,
                    platformCode = next.platformCode,
                    color = next.color,
                    textColor = next.textColor,
                    agencyName = next.agencyName,
                    agencyUrl = next.agencyUrl,
                    agencyLang = next.agencyLang,
                    tripShortName = next.tripShortName,
                    pickupType = next.pickupType,
                    dropOffType = next.dropOffType,
                    stopHeadsign = next.stopHeadsign,
                    directionId = next.directionId,
                    blockId = next.blockId,
                    timepoint = next.timepoint,
                    wheelchairAccessible = next.wheelchairAccessible,
                    bikesAllowed = next.bikesAllowed,
                    serviceException = next.serviceException,
                    serviceDays = next.serviceDays,
                    serviceStartDate = next.serviceStartDate,
                    serviceEndDate = next.serviceEndDate,
                    addedServiceDates = next.addedServiceDates,
                    removedServiceDates = next.removedServiceDates,
                    serviceExceptionsTruncated = next.serviceExceptionsTruncated,
                    arrivalTime = next.arrivalTime?.trim()?.takeIf { it.isNotEmpty() },
                    arrivalTimeSeconds = next.arrivalTimeSeconds,
                ),
        )
    }
}
