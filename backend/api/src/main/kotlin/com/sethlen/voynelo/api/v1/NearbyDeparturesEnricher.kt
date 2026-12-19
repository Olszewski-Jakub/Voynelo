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
 * Uses the same agency service date as the departures board. Missing boards stay null.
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
        val zone =
            runCatching { ZoneId.of(stop.timeZone ?: "UTC") }
                .getOrDefault(ZoneOffset.UTC)
        val now = clock.instant().atZone(zone)
        val serviceDate = now.toLocalDate()
        val afterSeconds = now.toLocalTime().toSecondOfDay()
        val board =
            try {
                departuresMergeService.stopDepartures(
                    stopId = stop.id,
                    serviceDate = serviceDate,
                    afterSeconds = afterSeconds,
                    limit = 5,
                )
            } catch (_: ScheduleNotFoundException) {
                return stop.copy(timeZone = stop.timeZone ?: zone.id, nextDeparture = null)
            } catch (_: IllegalArgumentException) {
                return stop.copy(timeZone = stop.timeZone ?: zone.id, nextDeparture = null)
            }
        val yesterday = serviceDate.minusDays(1)
        val overnightAfter = 86_400 + afterSeconds
        val overnight =
            try {
                departuresMergeService.stopDepartures(
                    stopId = stop.id,
                    serviceDate = yesterday,
                    afterSeconds = overnightAfter,
                    limit = 5,
                ).departures
                .filter { it.departureTimeSeconds >= overnightAfter }
                .map { it.copy(serviceDate = it.serviceDate ?: yesterday) }
            } catch (_: ScheduleNotFoundException) {
                emptyList()
            } catch (_: IllegalArgumentException) {
                emptyList()
            }
        val next =
            (overnight + board.departures).minByOrNull { departure ->
                val rowDate = departure.serviceDate ?: board.serviceDate
                rowDate.atStartOfDay(zone).plusSeconds(departure.departureTimeSeconds.toLong()).toInstant()
            } ?: return stop.copy(timeZone = board.timeZone, nextDeparture = null)
        val rowDate = next.serviceDate ?: board.serviceDate
        val departAt =
            rowDate
                .atStartOfDay(zone)
                .plusSeconds(next.departureTimeSeconds.toLong())
                .toInstant()
        val minutes = Duration.between(clock.instant(), departAt).toMinutes().toInt().coerceAtLeast(0)
        return stop.copy(
            timeZone = board.timeZone,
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
                    timeZone = board.timeZone,
                    minutesUntil = minutes,
                    delaySeconds = next.delaySeconds,
                    provenance = next.provenance,
                    plannedDepartureAt = next.plannedDepartureAt,
                    estimatedDepartureAt = next.estimatedDepartureAt,
                    mode = next.mode,
                ),
        )
    }
}
