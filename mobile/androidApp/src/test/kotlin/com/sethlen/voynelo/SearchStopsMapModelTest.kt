package com.sethlen.voynelo // pragma: allowlist secret // pragma: allowlist secret

import com.sethlen.voynelo.shared.domain.SearchStopHit // pragma: allowlist secret
import com.sethlen.voynelo.ui.search.searchStopMarkers // pragma: allowlist secret
import org.junit.Assert.assertEquals // pragma: allowlist secret
import org.junit.Test // pragma: allowlist secret

class SearchStopsMapModelTest {
    @Test
    fun markersKeepPublishedCoordinatesAndDropMissingOnes() {
        val stops =
            listOf(
                SearchStopHit(
                    id = "xx-aurora.transit/schedules/aurora:college-green",
                    name = "Aurora College Green",
                    lat = 53.3444,
                    lon = -6.2597,
                    providerId = "xx-aurora.transit",
                    feedId = "schedules",
                ),
                SearchStopHit(
                    id = "missing",
                    name = "Missing",
                    lat = null,
                    lon = null,
                    providerId = "xx-aurora.transit",
                    feedId = "schedules",
                ),
                SearchStopHit(
                    id = "out",
                    name = "Out of range",
                    lat = 91.0,
                    lon = -6.25,
                    providerId = "xx-aurora.transit",
                    feedId = "schedules",
                ),
            )
        val markers = searchStopMarkers(stops)
        assertEquals(listOf("xx-aurora.transit/schedules/aurora:college-green"), markers.map { it.id })
        assertEquals(53.3444, markers.single().lat, 0.0)
        assertEquals(-6.2597, markers.single().lon, 0.0)
    }
}
