package com.sethlen.voynelo.ingestion // pragma: allowlist secret

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

/**
 * Converts a GTFS service-day time to an Instant in the agency timezone.
 * Seconds beyond 24:00 roll onto the following local calendar day.
 * The interpretation is local midnight plus GTFS seconds.
 */
object GtfsServiceInstant {
    fun at(
        serviceDate: LocalDate,
        timeZone: String,
        seconds: Int,
    ): Instant {
        val zone =
            runCatching { ZoneId.of(timeZone) }
                .getOrDefault(ZoneOffset.UTC)
        return serviceDate.atStartOfDay(zone).plusSeconds(seconds.toLong()).toInstant()
    }
}

fun TripStopTime.withPlannedInstants(
    serviceDate: LocalDate,
    timeZone: String,
): TripStopTime {
    val arrivalSeconds = arrivalTimeSeconds
    val departureSeconds = departureTimeSeconds
    return copy(
        plannedArrivalAt =
            arrivalSeconds?.let { GtfsServiceInstant.at(serviceDate, timeZone, it) },
        plannedDepartureAt =
            departureSeconds?.let { GtfsServiceInstant.at(serviceDate, timeZone, it) },
        timeZone = timeZone.trim().takeIf { it.isNotEmpty() },
    )
}

fun RouteStopCall.withPlannedInstants(
    serviceDate: LocalDate,
    timeZone: String,
): RouteStopCall {
    val arrivalSeconds = arrivalTimeSeconds
    val departureSeconds = departureTimeSeconds
    return copy(
        plannedArrivalAt =
            arrivalSeconds?.let { GtfsServiceInstant.at(serviceDate, timeZone, it) },
        plannedDepartureAt =
            departureSeconds?.let { GtfsServiceInstant.at(serviceDate, timeZone, it) },
        timeZone = timeZone.trim().takeIf { it.isNotEmpty() },
    )
}

fun ScheduledDeparture.withDepartureInstants(
    serviceDate: LocalDate,
    timeZone: String,
): ScheduledDeparture {
    val rowDate = this.serviceDate ?: serviceDate
    val plannedSeconds = scheduledDepartureTimeSeconds ?: departureTimeSeconds
    val planned = GtfsServiceInstant.at(rowDate, timeZone, plannedSeconds)
    val estimated =
        when {
            freshness == "CANCELLED" -> null
            delaySeconds != null -> GtfsServiceInstant.at(rowDate, timeZone, departureTimeSeconds)
            else -> null
        }
    return copy(
        serviceDate = rowDate,
        plannedDepartureAt = planned,
        estimatedDepartureAt = estimated,
        timeZone = timeZone.trim().takeIf { it.isNotEmpty() },
    )
}

fun StopDeparturesResponse.withDepartureInstants(): StopDeparturesResponse =
    copy(
        departures =
            departures.map { row ->
                val zone =
                    row.timeZone?.trim()?.takeIf { it.isNotEmpty() }
                        ?: timeZone?.trim()?.takeIf { it.isNotEmpty() }
                if (zone == null) row else row.withDepartureInstants(serviceDate, zone)
            },
    )

fun RouteDeparturesResponse.withDepartureInstants(): RouteDeparturesResponse =
    copy(
        departures = departures.map { it.withDepartureInstants(serviceDate, timeZone) },
    )
