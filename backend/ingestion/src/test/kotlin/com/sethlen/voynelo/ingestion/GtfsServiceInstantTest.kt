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
}
