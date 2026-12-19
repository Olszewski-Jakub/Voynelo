package com.sethlen.voynelo.ingestion // pragma: allowlist secret

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.LocalDate

class GtfsServiceInstantTest {
    @Test
    fun `dublin winter morning stays on UTC`() {
        val instant =
            GtfsServiceInstant.at(
                serviceDate = LocalDate.of(2026, 3, 16),
                timeZone = "Europe/Dublin",
                seconds = 8 * 3600 + 6 * 60,
            )
        assertEquals(Instant.parse("2026-03-16T08:06:00Z"), instant)
    }

    @Test
    fun `dublin summer morning uses IST offset`() {
        val instant =
            GtfsServiceInstant.at(
                serviceDate = LocalDate.of(2026, 7, 1),
                timeZone = "Europe/Dublin",
                seconds = 8 * 3600 + 6 * 60,
            )
        assertEquals(Instant.parse("2026-07-01T07:06:00Z"), instant)
    }

    @Test
    fun `overnight GTFS seconds roll to the next local day`() {
        val instant =
            GtfsServiceInstant.at(
                serviceDate = LocalDate.of(2026, 12, 19),
                timeZone = "Europe/Dublin",
                seconds = 25 * 3600 + 15 * 60,
            )
        assertEquals(Instant.parse("2026-12-20T01:15:00Z"), instant)
    }

    @Test
    fun `planned stop clocks keep the agency timezone used to interpret them`() {
        val tripStop =
            TripStopTime(
                id = "xx-aurora.transit/schedules/aurora:college-green",
                externalId = "aurora:college-green",
                name = "Aurora College Green",
                lat = 53.3444,
                lon = -6.2597,
                stopSequence = 1,
                arrivalTime = "09:00:00",
                arrivalTimeSeconds = 9 * 3600,
                departureTime = "09:00:00",
                departureTimeSeconds = 9 * 3600,
            ).withPlannedInstants(LocalDate.of(2026, 12, 19), "Europe/Dublin")
        val routeStop =
            RouteStopCall(
                id = "xx-aurora.transit/schedules/aurora:college-green",
                externalId = "aurora:college-green",
                name = "Aurora College Green",
                lat = 53.3444,
                lon = -6.2597,
                stopSequence = 1,
                departureTime = "09:00:00",
                departureTimeSeconds = 9 * 3600,
            ).withPlannedInstants(LocalDate.of(2026, 12, 19), " Europe/Dublin ")
        val blankZone =
            RouteStopCall(
                id = "xx-aurora.transit/schedules/aurora:college-green",
                externalId = "aurora:college-green",
                name = "Aurora College Green",
                lat = null,
                lon = null,
                stopSequence = 1,
            ).withPlannedInstants(LocalDate.of(2026, 12, 19), "   ")
        assertEquals("Europe/Dublin", tripStop.timeZone)
        assertEquals(Instant.parse("2026-12-19T09:00:00Z"), tripStop.plannedDepartureAt)
        assertEquals("Europe/Dublin", routeStop.timeZone)
        assertEquals(null, blankZone.timeZone)
    }
}
