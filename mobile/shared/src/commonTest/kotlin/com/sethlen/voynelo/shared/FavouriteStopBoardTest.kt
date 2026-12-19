package com.sethlen.voynelo.shared // pragma: allowlist secret

import com.sethlen.voynelo.shared.domain.RouteDeparturesResponse // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ScheduleDataSource // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ScheduleFetch // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ScheduledDeparture // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.StopDeparturesResponse // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.favouriteRouteBoard // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.favouriteStopBoard // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.favouriteTimeZoneLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.favouriteBlockIdLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.favouriteApproximateTimepointLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedApproximateTimepointLabel // pragma: allowlist secret
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FavouriteStopBoardTest {
    @Test
    fun `current board keeps the remaining departure and cache timestamp`() {
        val board =
            favouriteStopBoard(
                fetch =
                    ScheduleFetch(
                        data =
                            StopDeparturesResponse(
                                stopId = "xx-aurora.transit/schedules/aurora:college-green",
                                stopName = "College Green",
                                serviceDate = "2026-12-19",
                                timeZone = "Europe/Dublin",
                                freshness = "SCHEDULED",
                                departures =
                                    listOf(
                                        departure("09:00:00", 9 * 3600, "CANCELLED"),
                                        departure(
                                            "23:45:00",
                                            23 * 3600 + 45 * 60,
                                            "SCHEDULED",
                                            platformCode = "CG1",
                                            stopCode = "SYN-CG",
                                            blockId = "SYN-BLOCK-B1",
                                            timepoint = 1,
                                        ),
                                    ),
                                platformCode = "CG1",
                                stopCode = "SYN-CG",
                                translatedStopName = "Coláiste Aurora (SYNTHETIC)",
                            ),
                        source = ScheduleDataSource.CACHE,
                        fetchedAtEpochMs = 1_700_000_000_000L,
                    ),
                currentServiceDate = "2026-12-19",
                afterSeconds = 16 * 3600,
            )
        assertEquals("23:45:00", board.next?.departureTime)
        assertTrue(board.fromCache)
        assertEquals(1_700_000_000_000L, board.fetchedAtEpochMs)
        assertEquals("Europe/Dublin", board.timeZone)
        assertEquals("Europe/Dublin", favouriteTimeZoneLabel(board))
        assertEquals("CG1", board.platformCode)
        assertEquals("SYN-CG", board.stopCode)
        assertEquals("Coláiste Aurora (SYNTHETIC)", board.translatedStopName)
        assertEquals("SYN-BLOCK-B1", favouriteBlockIdLabel(board))
        assertEquals(null, favouriteApproximateTimepointLabel(board))
        assertEquals("Approximate time", publishedApproximateTimepointLabel(0))
    }

    @Test
    fun `empty remaining board does not invent a departure`() {
        val board =
            favouriteStopBoard(
                fetch =
                    ScheduleFetch(
                        data =
                            StopDeparturesResponse(
                                stopId = "xx-aurora.transit/schedules/aurora:college-green",
                                stopName = "College Green",
                                serviceDate = "2026-12-20",
                                timeZone = "Europe/Dublin",
                                freshness = "SCHEDULED",
                                departures = emptyList(),
                                platformCode = "CG1",
                                stopCode = "SYN-CG",
                                translatedStopName = "Coláiste Aurora (SYNTHETIC)",
                            ),
                        source = ScheduleDataSource.NETWORK,
                        fetchedAtEpochMs = 1_700_000_000_000L,
                    ),
                currentServiceDate = "2026-12-20",
                afterSeconds = 9 * 3600,
            )
        assertNull(board.next)
        assertEquals(null, favouriteBlockIdLabel(board))
        assertEquals(null, favouriteApproximateTimepointLabel(board))
        assertEquals("CG1", board.platformCode)
        assertEquals("SYN-CG", board.stopCode)
        assertEquals("Coláiste Aurora (SYNTHETIC)", board.translatedStopName)
        assertEquals("Europe/Dublin", favouriteTimeZoneLabel(board))
        assertEquals(null, favouriteTimeZoneLabel(board.copy(timeZone = "  ")))
        assertTrue(board.fromCache.not())
    }

    @Test
    fun `route timetable keeps the remaining departure and cache timestamp`() {
        val board =
            favouriteRouteBoard(
                fetch =
                    ScheduleFetch(
                        data =
                            RouteDeparturesResponse(
                                routeId = "xx-aurora.transit/schedules/aurora:bus1",
                                routeShortName = "B1",
                                serviceDate = "2026-12-19",
                                timeZone = "Europe/Dublin",
                                freshness = "SCHEDULED",
                                departures =
                                    listOf(
                                        departure("09:00:00", 9 * 3600, "CANCELLED"),
                                        departure(
                                            "23:45:00",
                                            23 * 3600 + 45 * 60,
                                            "SCHEDULED",
                                            platformCode = "CG1",
                                            stopCode = "SYN-CG",
                                            blockId = "SYN-BLOCK-B1",
                                            timepoint = 1,
                                        ),
                                    ),
                            ),
                        source = ScheduleDataSource.CACHE,
                        fetchedAtEpochMs = 1_700_000_000_000L,
                    ),
                currentServiceDate = "2026-12-19",
                afterSeconds = 16 * 3600,
            )
        assertEquals("23:45:00", board.next?.departureTime)
        assertTrue(board.fromCache)
        assertEquals(1_700_000_000_000L, board.fetchedAtEpochMs)
        assertEquals("Europe/Dublin", board.timeZone)
        assertEquals("CG1", board.platformCode)
        assertEquals("SYN-CG", board.stopCode)
        assertEquals("SYN-BLOCK-B1", favouriteBlockIdLabel(board))
        assertEquals(null, favouriteApproximateTimepointLabel(board))
    }

    private fun departure(
        departureTime: String,
        departureTimeSeconds: Int,
        freshness: String,
        platformCode: String? = null,
        stopCode: String? = null,
        blockId: String? = null,
        timepoint: Int? = null,
    ) = ScheduledDeparture(
        tripId = "aurora:bus1:sa:out",
        routeId = "xx-aurora.transit/schedules/aurora:bus1",
        routeShortName = "B1",
        headsign = "Harbour",
        departureTime = departureTime,
        departureTimeSeconds = departureTimeSeconds,
        stopSequence = 1,
        serviceId = "aurora:saturday",
        freshness = freshness,
        platformCode = platformCode,
        stopCode = stopCode,
        blockId = blockId,
        timepoint = timepoint,
    )
}
