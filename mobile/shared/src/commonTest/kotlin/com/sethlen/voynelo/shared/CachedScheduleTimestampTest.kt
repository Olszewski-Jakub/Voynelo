package com.sethlen.voynelo.shared // pragma: allowlist secret

import com.sethlen.voynelo.shared.domain.cachedScheduleTimestampLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.SearchResponse // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.SearchRouteHit // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.SearchStopHit // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.searchCacheTimeZone // pragma: allowlist secret
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CachedScheduleTimestampTest {
    @Test
    fun `missing fetch time stays unavailable`() {
        assertEquals("Cache timestamp unavailable", cachedScheduleTimestampLabel(0L, "Europe/Dublin"))
        assertEquals("Cache timestamp unavailable", cachedScheduleTimestampLabel(-1L, "Europe/Dublin"))
    }

    @Test
    fun `cached departure timestamp uses the board timezone`() {
        val label = cachedScheduleTimestampLabel(1_700_000_000_000L, "Europe/Dublin")
        assertEquals("Cached departures fetched at 2023-11-14 22:13:20 Europe/Dublin", label)
    }

    @Test
    fun `blank timezone falls back to UTC`() {
        val label = cachedScheduleTimestampLabel(1_700_000_000_000L, "  ")
        assertTrue(label.contains("UTC"))
        assertTrue(label.startsWith("Cached departures fetched at "))
    }

    @Test
    fun `search cache timezone uses one published zone and omits mixed zones`() {
        val dublin =
            SearchResponse(
                query = "a",
                stops =
                    listOf(
                        SearchStopHit(
                            id = "xx-aurora.transit/schedules/aurora:college-green",
                            name = "College Green",
                            providerId = "xx-aurora",
                            feedId = "transit",
                            timeZone = "Europe/Dublin",
                        ),
                    ),
                routes =
                    listOf(
                        SearchRouteHit(
                            id = "xx-aurora.transit/schedules/aurora:bus1",
                            routeType = 3,
                            providerId = "xx-aurora",
                            feedId = "transit",
                            timeZone = "Europe/Dublin",
                        ),
                    ),
            )
        assertEquals("Europe/Dublin", searchCacheTimeZone(dublin))
        assertEquals("Europe/Dublin", searchCacheTimeZone(dublin.stops))
        val mixed =
            dublin.copy(
                routes = dublin.routes.map { it.copy(timeZone = "Europe/London") },
            )
        assertEquals(null, searchCacheTimeZone(mixed))
        assertEquals(null, searchCacheTimeZone(SearchResponse(query = "none")))
        assertEquals(null, searchCacheTimeZone(dublin.stops.map { it.copy(timeZone = "  ") }))
    }
}
