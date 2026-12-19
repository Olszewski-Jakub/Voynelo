package com.sethlen.voynelo.shared // pragma: allowlist secret

import com.sethlen.voynelo.shared.domain.DeparturesScheduleFetchDto // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.NearbyScheduleFetchDto // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.NearbyStop // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.NearbyStopsResponse // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ScheduleDataSource // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ScheduleFetch // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ScheduleFetchJson // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ScheduledDeparture // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.StopDeparturesResponse // pragma: allowlist secret
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ScheduleFetchJsonTest {
    @Test
    fun `nearby envelope preserves CACHE provenance without inventing stops`() {
        val fetch =
            ScheduleFetch(
                data =
                    NearbyStopsResponse(
                        lat = 53.344,
                        lon = -6.267,
                        radiusM = 800,
                        stops =
                            listOf(
                                NearbyStop(
                                    id = "xx-aurora.transit/schedules/aurora:harbour",
                                    externalId = "aurora:harbour",
                                    name = "Aurora Harbour",
                                    lat = 53.345,
                                    lon = -6.26,
                                    distanceM = 120.0,
                                    providerId = "xx-aurora",
                                    feedId = "transit",
                                ),
                            ),
                    ),
                source = ScheduleDataSource.CACHE,
                fetchedAtEpochMs = 1_700_000_000_000L,
            )

        val encoded = ScheduleFetchJson.encodeNearby(fetch)
        val decoded = ScheduleFetchJson.json.decodeFromString(NearbyScheduleFetchDto.serializer(), encoded)

        assertEquals("CACHE", decoded.source)
        assertEquals(1_700_000_000_000L, decoded.fetchedAtEpochMs)
        assertEquals(1, decoded.data.stops.size)
        assertEquals("Aurora Harbour", decoded.data.stops.first().name)
        assertTrue(encoded.contains("\"source\":\"CACHE\""))
    }

    @Test
    fun `departures envelope preserves STALE provenance and SCHEDULED row freshness`() {
        val fetch =
            ScheduleFetch(
                data =
                    StopDeparturesResponse(
                        stopId = "xx-aurora.transit/schedules/aurora:harbour",
                        stopName = "Aurora Harbour",
                        serviceDate = "2026-12-16",
                        timeZone = "Europe/Dublin",
                        freshness = "SCHEDULED",
                        sourceTimestamp = "2024-12-16T16:00:00Z",
                        receivedAt = "2024-12-16T16:00:30Z",
                        departures =
                            listOf(
                                ScheduledDeparture(
                                    tripId = "trip-1",
                                    routeId = "route-1",
                                    routeShortName = "B1",
                                    headsign = "Harbour",
                                    departureTime = "09:15:00",
                                    departureTimeSeconds = 33300,
                                    stopSequence = 1,
                                    serviceId = "weekday",
                                    freshness = "SCHEDULED",
                                ),
                            ),
                    ),
                source = ScheduleDataSource.STALE,
                fetchedAtEpochMs = 42L,
            )

        val encoded = ScheduleFetchJson.encodeDepartures(fetch)
        val decoded =
            ScheduleFetchJson.json.decodeFromString(DeparturesScheduleFetchDto.serializer(), encoded)

        assertEquals("STALE", decoded.source)
        assertEquals("SCHEDULED", decoded.data.freshness)
        assertEquals("SCHEDULED", decoded.data.departures.first().freshness)
        assertEquals("2024-12-16T16:00:00Z", decoded.data.sourceTimestamp)
        assertEquals("2024-12-16T16:00:30Z", decoded.data.receivedAt)
        assertTrue(encoded.contains("\"source\":\"STALE\""))
        // Envelope must not invent LIVE_OPERATOR when the board is schedule-only.
        assertTrue(!encoded.contains("LIVE_OPERATOR"))
    }

    @Test
    fun `network source name is stable for Swift ScheduleProvenance`() {
        assertEquals("NETWORK", ScheduleDataSource.NETWORK.name)
        assertEquals("CACHE", ScheduleDataSource.CACHE.name)
        assertEquals("STALE", ScheduleDataSource.STALE.name)
    }
}
