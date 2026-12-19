package com.sethlen.voynelo.shared // pragma: allowlist secret

import com.sethlen.voynelo.shared.domain.ScheduledDeparture // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.remainingBoardFreshness // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.remainingDepartures // pragma: allowlist secret
import kotlin.test.Test
import kotlin.test.assertEquals

class RemainingDeparturesTest {
    @Test
    fun `current service date hides departures already past`() {
        val remaining =
            remainingDepartures(
                departures =
                    listOf(
                        departure("aurora:bus1:sa:out", "09:06:00", 9 * 3600 + 6 * 60, "CANCELLED"),
                        departure("aurora:bus1:owl:out", "24:05:00", 24 * 3600 + 5 * 60, "SCHEDULED"),
                    ),
                boardServiceDate = "2026-12-19",
                currentServiceDate = "2026-12-19",
                afterSeconds = 13 * 3600 + 50 * 60,
            )
        assertEquals(listOf("24:05:00"), remaining.map { it.departureTime })
        assertEquals("SCHEDULED", remainingBoardFreshness("SCHEDULED", remaining))
    }

    @Test
    fun `another service date keeps the full timetable`() {
        val board =
            listOf(
                departure("aurora:bus1:wd:out", "08:06:00", 8 * 3600 + 6 * 60, "LIVE_OPERATOR"),
                departure("aurora:bus1:owl:out", "24:05:00", 24 * 3600 + 5 * 60, "SCHEDULED"),
            )
        val remaining =
            remainingDepartures(
                departures = board,
                boardServiceDate = "2026-12-18",
                currentServiceDate = "2026-12-19",
                afterSeconds = 16 * 3600,
            )
        assertEquals(board, remaining)
    }

    @Test
    fun `overnight departure stays until its GTFS time`() {
        val remaining =
            remainingDepartures(
                departures =
                    listOf(
                        departure("aurora:bus1:owl:out", "25:15:00", 25 * 3600 + 15 * 60, "SCHEDULED"),
                    ),
                boardServiceDate = "2026-12-19",
                currentServiceDate = "2026-12-19",
                afterSeconds = 23 * 3600,
            )
        assertEquals(listOf("25:15:00"), remaining.map { it.departureTime })
    }

    @Test
    fun `previous overnight row stays until its GTFS time after midnight`() {
        val remaining =
            remainingDepartures(
                departures =
                    listOf(
                        departure(
                            "aurora:bus1:owl:out",
                            "25:15:00",
                            25 * 3600 + 15 * 60,
                            "SCHEDULED",
                            serviceDate = "2026-12-19",
                        ),
                        departure(
                            "aurora:bus1:sa:out",
                            "09:14:00",
                            9 * 3600 + 14 * 60,
                            "CANCELLED",
                            serviceDate = "2026-12-20",
                        ),
                    ),
                boardServiceDate = "2026-12-20",
                currentServiceDate = "2026-12-20",
                afterSeconds = 30 * 60,
            )
        assertEquals(listOf("25:15:00", "09:14:00"), remaining.map { it.departureTime })
    }

    @Test
    fun `previous overnight row drops after it departs`() {
        val remaining =
            remainingDepartures(
                departures =
                    listOf(
                        departure(
                            "aurora:bus1:owl:out",
                            "25:15:00",
                            25 * 3600 + 15 * 60,
                            "SCHEDULED",
                            serviceDate = "2026-12-19",
                        ),
                    ),
                boardServiceDate = "2026-12-20",
                currentServiceDate = "2026-12-20",
                afterSeconds = 90 * 60,
            )
        assertEquals(emptyList(), remaining)
    }

    @Test
    fun `remaining cancelled rows make the board cancelled`() {
        val remaining =
            listOf(departure("aurora:bus1:sa:out", "23:10:00", 23 * 3600 + 10 * 60, "CANCELLED"))
        assertEquals("CANCELLED", remainingBoardFreshness("SCHEDULED", remaining))
    }

    @Test
    fun `stale source stays stale when remaining rows are schedule only`() {
        val remaining =
            listOf(departure("aurora:bus1:owl:out", "24:05:00", 24 * 3600 + 5 * 60, "SCHEDULED"))
        assertEquals("STALE", remainingBoardFreshness("STALE", remaining))
    }

    private fun departure(
        tripId: String,
        departureTime: String,
        departureTimeSeconds: Int,
        freshness: String,
        serviceDate: String? = null,
    ) = ScheduledDeparture(
        tripId = tripId,
        routeId = "aurora:bus1",
        departureTime = departureTime,
        departureTimeSeconds = departureTimeSeconds,
        stopSequence = 1,
        serviceId = "aurora:saturday",
        freshness = freshness,
        serviceDate = serviceDate,
    )
}
