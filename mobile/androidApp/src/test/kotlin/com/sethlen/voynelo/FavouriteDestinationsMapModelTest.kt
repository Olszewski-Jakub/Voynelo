package com.sethlen.voynelo // pragma: allowlist secret

import com.sethlen.voynelo.shared.domain.FavouriteDestination // pragma: allowlist secret
import com.sethlen.voynelo.ui.favourites.favouriteDestinationMarkers // pragma: allowlist secret
import org.junit.Assert.assertEquals // pragma: allowlist secret
import org.junit.Test // pragma: allowlist secret

class FavouriteDestinationsMapModelTest {
    @Test
    fun markersKeepStoredCoordinatesAndDropMissingOnes() {
        val destinations =
            listOf(
                FavouriteDestination(
                    destinationId = "dest-college",
                    name = "Aurora College Green",
                    stopId = "xx-aurora.transit/schedules/aurora:college-green",
                    lat = 53.3444,
                    lon = -6.2597,
                ),
                FavouriteDestination(
                    destinationId = "missing",
                    name = "Missing",
                    stopId = "missing",
                    lat = null,
                    lon = null,
                ),
                FavouriteDestination(
                    destinationId = "out",
                    name = "Out of range",
                    stopId = null,
                    lat = 91.0,
                    lon = -6.25,
                ),
                FavouriteDestination(
                    destinationId = "  ",
                    name = "Blank id",
                    stopId = "blank",
                    lat = 53.34,
                    lon = -6.25,
                ),
                FavouriteDestination(
                    destinationId = "no-stop",
                    name = "Saved pin",
                    stopId = "  ",
                    lat = 53.34,
                    lon = -6.258,
                ),
            )
        val markers = favouriteDestinationMarkers(destinations)
        assertEquals(listOf("dest-college", "no-stop"), markers.map { it.id })
        assertEquals("xx-aurora.transit/schedules/aurora:college-green", markers[0].stopId)
        assertEquals(null, markers[1].stopId)
        assertEquals(53.3444, markers[0].lat, 0.0)
        assertEquals(-6.2597, markers[0].lon, 0.0)
    }
}
