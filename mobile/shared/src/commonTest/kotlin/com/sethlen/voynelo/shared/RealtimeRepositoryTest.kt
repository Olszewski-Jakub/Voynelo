package com.sethlen.voynelo.shared // pragma: allowlist secret

import com.sethlen.voynelo.shared.data.KtorRealtimeRepository // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetDisruptionsUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetServiceAlertsUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetVehiclePositionsUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetViewportVehiclesUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ViewportBbox // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.toVehiclePositions // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.routeDisplayLabels // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.stopDisplayLabels // pragma: allowlist secret
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RealtimeRepositoryTest {
    @Test
    fun `vehicles map GPS markers only`() =
        runTest {
            val response =
                GetVehiclePositionsUseCase(repository(HttpStatusCode.OK, VEHICLES_JSON))(
                    "xx-aurora.transit",
                    "vehicle-positions",
                ).getOrThrow()
            assertEquals(1, response.vehicles.size)
            assertEquals("aurora:vehicle:1001", response.vehicles.single().vehicleId)
            assertEquals(53.3450, response.vehicles.single().lat)
            assertEquals(-6.2580, response.vehicles.single().lon)
            assertEquals("B1", response.vehicles.single().routeShortName)
            assertEquals("College Green City Loop (SYNTHETIC)", response.vehicles.single().routeLongName)
            assertEquals("BUS", response.vehicles.single().mode)
            assertEquals("Harbour via Trinity", response.vehicles.single().headsign)
            assertEquals("SYN-WD-OUT", response.vehicles.single().tripShortName)
            assertEquals("Aurora Transit (SYNTHETIC DEMO)", response.vehicles.single().agencyName)
            assertEquals("https://example.invalid/aurora", response.vehicles.single().agencyUrl)
            assertEquals("en", response.vehicles.single().agencyLang)
            assertEquals("Europe/Dublin", response.vehicles.single().timeZone)
            assertEquals("gtfs-rt-vehicle-position", response.vehicles.single().provenance)
            assertEquals("LIVE_OPERATOR", response.freshness)
        }

    @Test
    fun `stale vehicles may be empty without inventing coordinates`() =
        runTest {
            val response =
                GetVehiclePositionsUseCase(repository(HttpStatusCode.OK, STALE_VEHICLES_JSON))(
                    "xx-aurora.transit",
                    "vehicle-positions",
                ).getOrThrow()
            assertEquals("STALE", response.freshness)
            assertTrue(response.vehicles.isEmpty())
            assertTrue(response.notes.any { it.contains("STALE") })
        }

    @Test
    fun `alerts map disruptions payload`() =
        runTest {
            val response =
                GetServiceAlertsUseCase(repository(HttpStatusCode.OK, ALERTS_JSON))(
                    "xx-aurora.transit",
                    "service-alerts",
                ).getOrThrow()
            assertEquals(1, response.alerts.size)
            assertEquals("STOP_MOVED", response.alerts.single().effect)
            assertEquals("CONSTRUCTION", response.alerts.single().cause)
            assertEquals("LIVE_OPERATOR", response.freshness)
            assertEquals("2026-03-16T12:00:00Z", response.alerts.single().sourceTimestamp)
            assertEquals("2026-03-16T12:00:01Z", response.alerts.single().receivedAt)
            assertEquals("gtfs-rt-service-alert", response.alerts.single().provenance)
            assertEquals("B1", response.alerts.single().informedRoutes.single().shortName)
            assertEquals("College Green City Loop (SYNTHETIC)", response.alerts.single().informedRoutes.single().longName)
            assertEquals("1F6FEB", response.alerts.single().informedRoutes.single().color)
            assertEquals("Aurora Transit (SYNTHETIC DEMO)", response.alerts.single().informedRoutes.single().agencyName)
            assertEquals("https://example.invalid/aurora", response.alerts.single().informedRoutes.single().agencyUrl)
            assertEquals("en", response.alerts.single().informedRoutes.single().agencyLang)
            assertEquals("aurora:bus1", response.alerts.single().informedRoutes.single().externalId)
            assertEquals("aurora:harbour", response.alerts.single().informedStops.single().externalId)
            assertEquals(listOf("B1"), response.alerts.single().routeDisplayLabels())
            assertEquals(listOf("Aurora Harbour Terminal (SYN-HARBOUR)"), response.alerts.single().stopDisplayLabels())
        }

    @Test
    fun `bbox vehicles keep published GPS coordinates`() =
        runTest {
            val bbox = ViewportBbox.around(53.34440, -6.25970, 1500)
            val response =
                GetViewportVehiclesUseCase(repository(HttpStatusCode.OK, BBOX_VEHICLES_JSON))(bbox)
                    .getOrThrow()
            assertEquals(1, response.vehicles.size)
            assertEquals("aurora:vehicle:1001", response.vehicles.single().vehicleId)
            assertEquals(53.3450, response.vehicles.single().lat)
            assertEquals("LIVE_OPERATOR", response.freshness)
            assertEquals("https://example.invalid/aurora", response.toVehiclePositions().vehicles.single().agencyUrl)
            assertEquals("en", response.toVehiclePositions().vehicles.single().agencyLang)
            assertTrue(bbox.split(',').size == 4)
        }

    @Test
    fun `visible region bbox uses spec order and rejects oversized spans`() {
        assertEquals(
            "53.33,-6.28,53.36,-6.24",
            ViewportBbox.fromVisibleRegion(53.33, -6.28, 53.36, -6.24),
        )
        assertEquals(null, ViewportBbox.fromVisibleRegion(53.0, -6.0, 59.0, -6.0))
        assertEquals(null, ViewportBbox.fromVisibleRegion(Double.NaN, -6.28, 53.36, -6.24))
    }

    @Test
    fun `disruptions map loaded alerts and keep unavailable notes`() =
        runTest {
            val response =
                GetDisruptionsUseCase(repository(HttpStatusCode.OK, DISRUPTIONS_JSON))().getOrThrow()
            assertEquals(1, response.alerts.size)
            assertEquals("STOP_MOVED", response.alerts.single().effect)
            assertEquals("LIVE_OPERATOR", response.freshness)
            assertEquals("2026-03-16T12:00:00Z", response.alerts.single().sourceTimestamp)
            assertEquals("B1", response.alerts.single().toServiceAlert().informedRoutes.single().shortName)
            assertEquals("College Green City Loop (SYNTHETIC)", response.alerts.single().toServiceAlert().informedRoutes.single().longName)
            assertEquals("aurora:bus1", response.alerts.single().toServiceAlert().informedRoutes.single().externalId)
            assertEquals("aurora:harbour", response.alerts.single().toServiceAlert().informedStops.single().externalId)
            assertEquals("Aurora Harbour Terminal (SYN-HARBOUR)", response.alerts.single().toServiceAlert().stopDisplayLabels().single())
            val unloaded =
                GetDisruptionsUseCase(repository(HttpStatusCode.OK, DISRUPTIONS_UNLOADED_JSON))().getOrThrow()
            assertTrue(unloaded.alerts.isEmpty())
            assertTrue(unloaded.notes.any { it.contains("unavailable, not all-clear") })
        }

    private fun repository(
        status: HttpStatusCode,
        body: String,
    ): KtorRealtimeRepository = KtorRealtimeRepository(mockClient(status, body))

    private fun mockClient(
        status: HttpStatusCode,
        body: String,
    ): HttpClient {
        val engine =
            MockEngine {
                respond(
                    content = body,
                    status = status,
                    headers = headersOf(HttpHeaders.ContentType, "application/json"),
                )
            }
        return HttpClient(engine) {
            install(ContentNegotiation) {
                json(Json { ignoreUnknownKeys = true })
            }
        }
    }

    companion object {
        private val VEHICLES_JSON =
            """
            {
              "providerId":"xx-aurora.transit",
              "feedId":"vehicle-positions",
              "freshness":"LIVE_OPERATOR",
              "sourceTimestamp":"2026-03-16T12:00:00Z",
              "receivedAt":"2026-03-16T12:00:01Z",
              "vehicles":[
                {
                  "entityId":"bus1",
                  "tripId":"xx-aurora.transit/schedules/aurora:bus1:wd:out",
                  "routeId":"xx-aurora.transit/schedules/aurora:bus1",
                  "vehicleId":"aurora:vehicle:1001",
                  "vehicleLabel":"1001",
                  "lat":53.3450,
                  "lon":-6.2580,
                  "bearing":90.0,
                  "currentStopSequence":2,
                  "stopId":null,
                  "currentStatus":"IN_TRANSIT_TO",
                  "freshness":"LIVE_OPERATOR",
                  "sourceTimestamp":"2026-03-16T12:00:00Z",
                  "routeShortName":"B1",
                  "routeLongName":"College Green City Loop (SYNTHETIC)",
                  "mode":"BUS",
                  "headsign":"Harbour via Trinity",
                  "tripShortName":"SYN-WD-OUT",
                  "agencyName":"Aurora Transit (SYNTHETIC DEMO)",
                  "agencyUrl":"https://example.invalid/aurora",
                  "agencyLang":"en",
                  "timeZone":"Europe/Dublin",
                  "provenance":"gtfs-rt-vehicle-position"
                }
              ],
              "notes":["Positions come from trusted local GTFS-RT protobuf only; live coverage is not claimed."]
            }
            """.trimIndent()

        private val STALE_VEHICLES_JSON =
            """
            {
              "providerId":"xx-aurora.transit",
              "feedId":"vehicle-positions",
              "freshness":"STALE",
              "sourceTimestamp":"2026-03-16T10:00:00Z",
              "receivedAt":"2026-03-16T12:00:01Z",
              "vehicles":[],
              "notes":[
                "Positions come from trusted local GTFS-RT protobuf only; live coverage is not claimed.",
                "Feed marked STALE against proposedMaxAgeSeconds; vehicle markers withheld."
              ]
            }
            """.trimIndent()

        private val ALERTS_JSON =
            """
            {
              "providerId":"xx-aurora.transit",
              "feedId":"service-alerts",
              "freshness":"LIVE_OPERATOR",
              "sourceTimestamp":"2026-03-16T12:00:00Z",
              "receivedAt":"2026-03-16T12:00:01Z",
              "alerts":[
                {
                  "entityId":"alert1",
                  "cause":"CONSTRUCTION",
                  "effect":"STOP_MOVED",
                  "headerText":"Harbour works",
                  "descriptionText":"Temporary stop relocation",
                  "routeIds":["xx-aurora.transit/schedules/aurora:bus1"],
                  "stopIds":["xx-aurora.transit/schedules/aurora:harbour"],
                  "informedRoutes":[{"id":"xx-aurora.transit/schedules/aurora:bus1","shortName":"B1","longName":"College Green City Loop (SYNTHETIC)","mode":"BUS","color":"1F6FEB","textColor":"FFFFFF","agencyName":"Aurora Transit (SYNTHETIC DEMO)","agencyUrl":"https://example.invalid/aurora","agencyLang":"en","externalId":"aurora:bus1"}],
                  "informedStops":[{"id":"xx-aurora.transit/schedules/aurora:harbour","name":"Aurora Harbour Terminal","stopCode":"SYN-HARBOUR","externalId":"aurora:harbour"}],
                  "activeStart":"2026-03-16T08:00:00Z",
                  "activeEnd":null,
                  "freshness":"LIVE_OPERATOR",
                  "sourceTimestamp":"2026-03-16T12:00:00Z",
                  "receivedAt":"2026-03-16T12:00:01Z",
                  "provenance":"gtfs-rt-service-alert"
                }
              ],
              "notes":["Synthetic/local protobuf only."]
            }
            """.trimIndent()

        private val BBOX_VEHICLES_JSON =
            """
            {
              "bbox":"53.33,-6.28,53.36,-6.24",
              "freshness":"LIVE_OPERATOR",
              "vehicles":[
                {
                  "providerId":"xx-aurora.transit",
                  "feedId":"vehicle-positions",
                  "entityId":"bus1",
                  "vehicleId":"aurora:vehicle:1001",
                  "lat":53.3450,
                  "lon":-6.2580,
                  "freshness":"LIVE_OPERATOR",
                  "agencyName":"Aurora Transit (SYNTHETIC DEMO)",
                  "agencyUrl":"https://example.invalid/aurora",
                  "agencyLang":"en"
                }
              ],
              "feeds":[
                {
                  "providerId":"xx-aurora.transit",
                  "feedId":"vehicle-positions",
                  "freshness":"LIVE_OPERATOR",
                  "sourceTimestamp":"2026-03-16T12:00:00Z"
                }
              ],
              "notes":["Positions come from trusted local GTFS-RT protobuf only; live coverage is not claimed."]
            }
            """.trimIndent()

        private val DISRUPTIONS_JSON =
            """
            {
              "freshness":"LIVE_OPERATOR",
              "alerts":[
                {
                  "providerId":"xx-aurora.transit",
                  "feedId":"service-alerts",
                  "entityId":"alert1",
                  "cause":"CONSTRUCTION",
                  "effect":"STOP_MOVED",
                  "headerText":"Harbour works",
                  "routeIds":["xx-aurora.transit/schedules/aurora:bus1"],
                  "stopIds":["xx-aurora.transit/schedules/aurora:harbour"],
                  "informedRoutes":[{"id":"xx-aurora.transit/schedules/aurora:bus1","shortName":"B1","longName":"College Green City Loop (SYNTHETIC)","color":"1F6FEB","textColor":"FFFFFF","agencyName":"Aurora Transit (SYNTHETIC DEMO)","agencyUrl":"https://example.invalid/aurora","agencyLang":"en","externalId":"aurora:bus1"}],
                  "informedStops":[{"id":"xx-aurora.transit/schedules/aurora:harbour","name":"Aurora Harbour Terminal","stopCode":"SYN-HARBOUR","externalId":"aurora:harbour"}],
                  "freshness":"LIVE_OPERATOR",
                  "sourceTimestamp":"2026-03-16T12:00:00Z",
                  "receivedAt":"2026-03-16T12:00:01Z"
                }
              ],
              "feeds":[
                {
                  "providerId":"xx-aurora.transit",
                  "feedId":"service-alerts",
                  "freshness":"LIVE_OPERATOR"
                }
              ],
              "notes":["Synthetic/local protobuf only."]
            }
            """.trimIndent()

        private val DISRUPTIONS_UNLOADED_JSON =
            """
            {
              "freshness":"UNKNOWN",
              "alerts":[],
              "feeds":[],
              "notes":["No GTFS-RT service-alerts feed loaded. Disruptions are unavailable, not all-clear."]
            }
            """.trimIndent()
    }
}
