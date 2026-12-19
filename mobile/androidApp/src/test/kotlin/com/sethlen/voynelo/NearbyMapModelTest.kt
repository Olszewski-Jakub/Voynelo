package com.sethlen.voynelo // pragma: allowlist secret

import com.sethlen.voynelo.data.map.MapStyleConfig // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.NearbyStop // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.VehiclePosition // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.VehiclePositionsResponse // pragma: allowlist secret
import com.sethlen.voynelo.ui.nearby.NearbyVehiclesState // pragma: allowlist secret
import com.sethlen.voynelo.ui.nearby.VehicleMarker // pragma: allowlist secret
import com.sethlen.voynelo.ui.nearby.mapBounds // pragma: allowlist secret
import com.sethlen.voynelo.ui.nearby.nearbyStopMarkers // pragma: allowlist secret
import com.sethlen.voynelo.ui.nearby.filterVehicleMarkers // pragma: allowlist secret
import com.sethlen.voynelo.ui.nearby.nearbyVehiclesState // pragma: allowlist secret
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NearbyMapModelTest {
    private val centerLat = 53.34440
    private val centerLon = -6.25970

    @Test
    fun stopMarkersUseOnlyPublishedFiniteCoordinates() {
        val stops =
            listOf(
                stop("a", lat = 53.3450, lon = -6.2580),
                stop("missing", lat = null, lon = null),
                stop("nan", lat = Double.NaN, lon = -6.25),
                stop("outOfRange", lat = 91.0, lon = -6.25),
            )

        val markers = nearbyStopMarkers(stops)

        assertEquals(listOf("a"), markers.map { it.id })
        assertEquals(53.3450, markers.single().lat, 0.0)
        assertEquals(-6.2580, markers.single().lon, 0.0)
    }

    @Test
    fun vehicleMarkersRequireLiveOperatorFiniteGpsInsideRadius() {
        val response =
            vehicles(
                feedFreshness = "LIVE_OPERATOR",
                VehiclePosition(entityId = "ok", vehicleLabel = "1001", lat = 53.3450, lon = -6.2580, freshness = "LIVE_OPERATOR"),
                VehiclePosition(entityId = "nan", lat = Double.NaN, lon = -6.2580, freshness = "LIVE_OPERATOR"),
                VehiclePosition(entityId = "inf", lat = 53.3450, lon = Double.POSITIVE_INFINITY, freshness = "LIVE_OPERATOR"),
                VehiclePosition(entityId = "stale", lat = 53.3450, lon = -6.2580, freshness = "STALE"),
                VehiclePosition(entityId = "predicted", lat = 53.3450, lon = -6.2580, freshness = "PREDICTED"),
                VehiclePosition(entityId = "unknown", lat = 53.3450, lon = -6.2580, freshness = "mystery"),
                VehiclePosition(entityId = "far", lat = 53.2700, lon = -9.0500, freshness = "LIVE_OPERATOR"),
            )

        val state = nearbyVehiclesState(response, "Demo feed", centerLat, centerLon, radiusM = 2000)

        val shown = state as NearbyVehiclesState.Shown
        assertEquals(listOf("ok"), shown.markers.map { it.entityId })
        assertEquals("1001", shown.markers.single().label)
        assertEquals("2026-03-16T12:00:00Z", shown.sourceTimestamp)
    }

    @Test
    fun viewportFilterUsesVisibleBoundsInsteadOfNearbyRadius() {
        val response =
            vehicles(
                feedFreshness = "LIVE_OPERATOR",
                VehiclePosition(entityId = "inside", lat = 53.3500, lon = -6.2580, freshness = "LIVE_OPERATOR"),
                VehiclePosition(entityId = "outside", lat = 53.3700, lon = -6.2580, freshness = "LIVE_OPERATOR"),
                VehiclePosition(entityId = "nogps", lat = Double.NaN, lon = -6.2580, freshness = "LIVE_OPERATOR"),
            )
        val viewport =
            com.sethlen.voynelo.ui.nearby.VisibleVehicleBounds( // pragma: allowlist secret
                minLat = 53.34,
                minLon = -6.27,
                maxLat = 53.36,
                maxLon = -6.25,
            )
        val state =
            nearbyVehiclesState(
                response,
                "Demo feed",
                centerLat,
                centerLon,
                radiusM = 200,
                viewport = viewport,
            ) as NearbyVehiclesState.Shown
        assertEquals(listOf("inside"), state.markers.map { it.entityId })
    }

    @Test
    fun routeFilterKeepsMatchingVehicleMarkersOnly() {
        val response =
            vehicles(
                feedFreshness = "LIVE_OPERATOR",
                VehiclePosition(
                    entityId = "b1",
                    tripId = "xx-aurora.transit/schedules/aurora:bus1:wd:out",
                    routeId = "xx-aurora.transit/schedules/aurora:bus1",
                    lat = 53.3450,
                    lon = -6.2580,
                    freshness = "LIVE_OPERATOR",
                ),
                VehiclePosition(
                    entityId = "t1",
                    routeId = "xx-aurora.transit/schedules/aurora:tram1",
                    lat = 53.3451,
                    lon = -6.2581,
                    freshness = "LIVE_OPERATOR",
                ),
            )
        val shown =
            nearbyVehiclesState(response, "Demo feed", centerLat, centerLon, radiusM = 2000)
                as NearbyVehiclesState.Shown
        val filtered = filterVehicleMarkers(shown.markers, "aurora:bus1")
        assertEquals(listOf("b1"), filtered.map { it.entityId })
        assertEquals("xx-aurora.transit/schedules/aurora:bus1:wd:out", filtered.single().tripId)
        assertEquals(2, filterVehicleMarkers(shown.markers, null).size)
        val unrouted =
            shown.markers +
                VehicleMarker(entityId = "noroute", label = "noroute", lat = 53.3450, lon = -6.2580, routeId = null)
        assertEquals(listOf("b1"), filterVehicleMarkers(unrouted, "aurora:bus1").map { it.entityId })
        val positions =
            listOf(
                VehiclePosition(
                    entityId = "b1",
                    routeId = "xx-aurora.transit/schedules/aurora:bus1",
                    lat = 53.3450,
                    lon = -6.2580,
                    freshness = "LIVE_OPERATOR",
                ),
                VehiclePosition(
                    entityId = "noroute",
                    lat = 53.3450,
                    lon = -6.2580,
                    freshness = "LIVE_OPERATOR",
                ),
            )
        assertEquals(
            listOf("b1"),
            com.sethlen.voynelo.ui.nearby.filterVehiclePositions(positions, "aurora:bus1").map { it.entityId }, // pragma: allowlist secret
        )
    }

    @Test
    fun staleFeedWithholdsAllVehicleMarkers() {
        val response =
            vehicles(
                feedFreshness = "STALE",
                VehiclePosition(entityId = "ok", lat = 53.3450, lon = -6.2580, freshness = "LIVE_OPERATOR"),
            )

        val state = nearbyVehiclesState(response, "Demo feed", centerLat, centerLon, radiusM = 2000)

        assertTrue(state is NearbyVehiclesState.Withheld)
        assertTrue((state as NearbyVehiclesState.Withheld).reason.contains("stale"))
    }

    @Test
    fun feedWithoutGpsRowsProducesNoMarkers() {
        val response = vehicles(feedFreshness = "LIVE_OPERATOR")

        val state = nearbyVehiclesState(response, "Demo feed", centerLat, centerLon, radiusM = 2000)

        assertTrue(state is NearbyVehiclesState.Withheld)
    }

    @Test
    fun boundsCoverValidPointsAndDetectSinglePoint() {
        val bounds = mapBounds(listOf(53.34 to -6.26, 53.35 to -6.25, Double.NaN to 0.0))
        assertNotNull(bounds)
        assertEquals(53.35, bounds!!.north, 0.0)
        assertEquals(53.34, bounds.south, 0.0)
        assertEquals(-6.25, bounds.east, 0.0)
        assertEquals(-6.26, bounds.west, 0.0)
        assertTrue(mapBounds(listOf(53.34 to -6.26))!!.isSinglePoint)
        assertNull(mapBounds(emptyList()))
    }

    @Test
    fun styleConfigRequiresAttributionAndTracksKeyPresence() {
        val withKey = MapStyleConfig.validated(mapsApiKey = "demo-key", attribution = "Maps © Google")
        assertNotNull(withKey)
        assertTrue(withKey!!.mapsApiKeyPresent)
        assertEquals("Maps © Google", withKey.attribution)

        val withoutKey = MapStyleConfig.validated(mapsApiKey = "  ", attribution = "Maps © Google")
        assertNotNull(withoutKey)
        assertTrue(!withoutKey!!.mapsApiKeyPresent)

        assertNull(MapStyleConfig.validated(mapsApiKey = "demo-key", attribution = " "))
    }

    @Test
    fun buildConfigDefaultsAttributeGoogleMaps() {
        val config = MapStyleConfig.fromBuildConfig()
        assertNotNull(config)
        assertTrue(config!!.attribution.contains("Google"))
        // Debug CI builds ship without a Maps key; list UI must still work.
        assertTrue(!config.mapsApiKeyPresent)
    }

    private fun stop(
        id: String,
        lat: Double?,
        lon: Double?,
    ) = NearbyStop(
        id = id,
        externalId = id,
        name = "Stop $id",
        lat = lat,
        lon = lon,
        distanceM = 100.0,
        providerId = "xx-aurora.transit",
        feedId = "static",
    )

    private fun vehicles(
        feedFreshness: String,
        vararg rows: VehiclePosition,
    ) = VehiclePositionsResponse(
        providerId = "xx-aurora.transit",
        feedId = "vehicle-positions",
        freshness = feedFreshness,
        sourceTimestamp = "2026-03-16T12:00:00Z",
        vehicles = rows.toList(),
    )
}
