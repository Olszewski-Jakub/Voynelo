package com.sethlen.voynelo.shared // pragma: allowlist secret

import com.sethlen.voynelo.shared.data.KtorJourneyRepository // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.RepositoryException // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.AppError // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.JourneyPlanRequest // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.JourneyStatus // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.PlanJourneyUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.itineraryClockTimeZone // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedDropOffLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedPickupLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedWheelchairLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedBikesLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedServiceExceptionLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedServiceDayNames // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedServiceDates // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedServiceDateList // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedStopHeadsignLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedDistinctArrival // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedDistinctPlanned // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedOvernightPlanned // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedStopCoordinate // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedStopCodeLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedAgencyLang // pragma: allowlist secret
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
import kotlin.test.assertIs
import kotlin.test.assertTrue

class JourneyRepositoryTest {
    @Test
    fun `unavailable decodes 503 body without inventing legs`() =
        runTest {
            val response =
                PlanJourneyUseCase(repository(HttpStatusCode.ServiceUnavailable, UNAVAILABLE_JSON))(
                    DEMO_REQUEST,
                ).getOrThrow()
            assertEquals(JourneyStatus.UNAVAILABLE, response.status)
            assertEquals("OTP disabled", response.reason)
            assertTrue(response.itineraries.isEmpty())
        }

    @Test
    fun `no route passes through honest empty itineraries`() =
        runTest {
            val response =
                PlanJourneyUseCase(repository(HttpStatusCode.OK, NO_ROUTE_JSON))(DEMO_REQUEST).getOrThrow()
            assertEquals(JourneyStatus.NO_ROUTE, response.status)
            assertTrue(response.itineraries.isEmpty())
            assertEquals("OTP returned no itineraries for the requested OD/time.", response.reason)
        }

    @Test
    fun `itineraries pass through without client fabrication`() =
        runTest {
            val response =
                PlanJourneyUseCase(repository(HttpStatusCode.OK, ITINERARIES_JSON))(DEMO_REQUEST)
                    .getOrThrow()
            assertEquals(JourneyStatus.ITINERARIES, response.status)
            assertEquals(1, response.itineraries.size)
            assertEquals(2, response.itineraries[0].legs.size)
            assertEquals("BUS", response.itineraries[0].legs[1].mode)
            assertEquals(600L, response.itineraries[0].durationSeconds)
            assertEquals("B1", response.itineraries[0].legs[1].routeShortName)
            assertEquals("aurora:aurora:bus1", response.itineraries[0].legs[1].routeId)
            assertEquals("aurora:aurora:bus1:sa:out", response.itineraries[0].legs[1].tripId)
            assertEquals("xx-aurora.transit/schedules/aurora:bus1:sa:out", response.itineraries[0].legs[1].canonicalTripId)
            assertEquals("CANCELLED", response.itineraries[0].legs[1].freshness)
            assertEquals("CG1", response.itineraries[0].legs[1].fromPlatformCode)
            assertEquals("SYN-CG", response.itineraries[0].legs[1].fromStopCode)
            assertEquals("SYN-HARBOUR", response.itineraries[0].legs[1].toStopCode)
            assertEquals("Coláiste Aurora (SYNTHETIC)", response.itineraries[0].legs[1].fromTranslatedStopName)
            assertEquals("Críochfort Cuain Aurora (SYNTHETIC)", response.itineraries[0].legs[1].toTranslatedStopName)
            assertEquals(null, response.itineraries[0].legs[0].fromTranslatedStopName)
            assertEquals(null, response.itineraries[0].legs[1].toPlatformCode)
            assertEquals("Harbour via Trinity", response.itineraries[0].legs[1].headsign)
            assertEquals("College Green City Loop (SYNTHETIC)", response.itineraries[0].legs[1].routeLongName)
            assertEquals(null, response.itineraries[0].legs[0].routeLongName)
            assertEquals("Aurora Transit (SYNTHETIC DEMO)", response.itineraries[0].legs[1].agencyName)
            assertEquals(null, response.itineraries[0].legs[0].agencyName)
            assertEquals("https://example.invalid/aurora", response.itineraries[0].legs[1].agencyUrl)
            assertEquals(null, response.itineraries[0].legs[0].agencyUrl)
            assertEquals("en", response.itineraries[0].legs[1].agencyLang)
            assertEquals("en", publishedAgencyLang(response.itineraries[0].legs[1].agencyLang))
            assertEquals(null, response.itineraries[0].legs[0].agencyLang)
            assertEquals("SYN-SA-OUT", response.itineraries[0].legs[1].tripShortName)
            assertEquals(null, response.itineraries[0].legs[0].tripShortName)
            assertEquals(0, response.itineraries[0].legs[1].directionId)
            assertEquals(0, response.itineraries[0].legs[1].fromPickupType)
            assertEquals(1, response.itineraries[0].legs[1].fromDropOffType)
            assertEquals(0, response.itineraries[0].legs[1].toDropOffType)
            assertEquals("SYN-BLOCK-B1", response.itineraries[0].legs[1].blockId)
            assertEquals(0, response.itineraries[0].legs[1].fromTimepoint)
            assertEquals(1, response.itineraries[0].legs[1].toTimepoint)
            assertEquals(null, response.itineraries[0].legs[0].blockId)
            assertEquals(null, response.itineraries[0].legs[0].fromTimepoint)
            assertEquals(1, response.itineraries[0].legs[1].wheelchairAccessible)
            assertEquals(1, response.itineraries[0].legs[1].bikesAllowed)
            assertEquals(1, response.itineraries[0].legs[1].serviceException)
            assertEquals(null, response.itineraries[0].legs[0].serviceException)
            assertEquals("Saturday", publishedServiceDayNames(response.itineraries[0].legs[1].serviceDays))
            assertEquals("2026-01-01" to "2026-12-31", publishedServiceDates(response.itineraries[0].legs[1].serviceStartDate, response.itineraries[0].legs[1].serviceEndDate))
            assertEquals("2026-03-28", publishedServiceDateList(response.itineraries[0].legs[1].removedServiceDates))
            assertEquals(null, response.itineraries[0].legs[1].addedServiceDates)
            assertEquals(null, response.itineraries[0].legs[0].removedServiceDates)
            assertEquals("Stop headsign: Harbour via Trinity (SYNTHETIC STOP)", publishedStopHeadsignLabel(response.itineraries[0].legs[1].toStopHeadsign))
            assertEquals(null, response.itineraries[0].legs[1].fromStopHeadsign)
            assertEquals(null, publishedStopHeadsignLabel(response.itineraries[0].legs[0].toStopHeadsign))
            assertEquals("09:12:00", publishedDistinctArrival(response.itineraries[0].legs[1].toArrivalTime, response.itineraries[0].legs[1].toDepartureTime))
            assertEquals(null, publishedDistinctArrival(response.itineraries[0].legs[1].fromArrivalTime, response.itineraries[0].legs[1].fromDepartureTime))
            assertEquals(null, response.itineraries[0].legs[0].toArrivalTime)
            assertEquals("2026-12-19T09:12:00Z", publishedDistinctPlanned(response.itineraries[0].legs[1].toPlannedArrivalAt, response.itineraries[0].legs[1].endTime))
            assertEquals(null, publishedDistinctPlanned(response.itineraries[0].legs[1].fromPlannedDepartureAt, response.itineraries[0].legs[1].startTime))
            assertEquals(null, response.itineraries[0].legs[0].toPlannedArrivalAt)
            assertEquals("Aurora Trinity Gate", response.itineraries[0].legs[1].intermediateStops?.single()?.name)
            assertEquals(2, response.itineraries[0].legs[1].intermediateStops?.single()?.stopSequence)
            assertEquals("09:06:00", response.itineraries[0].legs[1].intermediateStops?.single()?.departureTime)
            assertEquals("2026-12-19T09:09:00Z", response.itineraries[0].legs[1].intermediateStops?.single()?.estimatedDepartureAt)
            assertEquals(180, response.itineraries[0].legs[1].intermediateStops?.single()?.delaySeconds)
            assertEquals("Stop code: SYN-TRINITY", publishedStopCodeLabel(response.itineraries[0].legs[1].intermediateStops?.single()?.stopCode))
            assertEquals(null, publishedOvernightPlanned(response.itineraries[0].legs[1].intermediateStops?.single()?.departureTime, response.itineraries[0].legs[1].intermediateStops?.single()?.plannedDepartureAt))
            assertEquals("2026-12-20T00:05:00Z", publishedOvernightPlanned("24:05:00", "2026-12-20T00:05:00Z"))
            assertEquals(53.3444 to -6.2597, publishedStopCoordinate(response.itineraries[0].legs[1].fromLat, response.itineraries[0].legs[1].fromLon))
            assertEquals(53.3439 to -6.2546, publishedStopCoordinate(response.itineraries[0].legs[1].intermediateStops?.single()?.lat, response.itineraries[0].legs[1].intermediateStops?.single()?.lon))
            assertEquals(null, publishedStopCoordinate(response.itineraries[0].legs[0].fromLat, response.itineraries[0].legs[0].fromLon))
            assertEquals(null, publishedStopCoordinate(91.0, -6.25))
            assertEquals("xx-aurora.transit/schedules/aurora:college-green", response.itineraries[0].legs[1].fromCanonicalStopId)
            assertEquals("xx-aurora.transit/schedules/aurora:harbour", response.itineraries[0].legs[1].toCanonicalStopId)
            assertEquals(null, response.itineraries[0].legs[0].fromCanonicalStopId)
            assertEquals("xx-aurora.transit/schedules/aurora:bus1", response.itineraries[0].legs[1].canonicalRouteId)
            assertEquals("aurora:bus1", response.itineraries[0].legs[1].routeExternalId)
            assertEquals("xx-aurora.transit", response.itineraries[0].legs[1].providerId)
            assertEquals("schedules", response.itineraries[0].legs[1].feedId)
            assertEquals(null, response.itineraries[0].legs[0].canonicalRouteId)
            assertEquals(null, response.itineraries[0].legs[0].routeExternalId)
            assertEquals(null, response.itineraries[0].legs[0].providerId)
            assertEquals(null, response.itineraries[0].legs[0].feedId)
            assertEquals("gtfs-rt-trip-update", response.itineraries[0].legs[1].intermediateStops?.single()?.provenance)
            assertEquals("2024-12-16T16:00:00Z", response.itineraries[0].legs[1].intermediateStops?.single()?.sourceTimestamp)
            assertEquals(null, response.itineraries[0].legs[0].intermediateStops)
            assertEquals(null, publishedServiceDayNames(response.itineraries[0].legs[0].serviceDays))
            assertEquals(null, publishedServiceDates(response.itineraries[0].legs[0].serviceStartDate, response.itineraries[0].legs[0].serviceEndDate))
            assertEquals("Added by calendar exception", publishedServiceExceptionLabel(response.itineraries[0].legs[1].serviceException))
            assertEquals(null, response.itineraries[0].legs[0].wheelchairAccessible)
            assertEquals("Wheelchair accessible", publishedWheelchairLabel(response.itineraries[0].legs[1].wheelchairAccessible))
            assertEquals("Bikes allowed", publishedBikesLabel(response.itineraries[0].legs[1].bikesAllowed))
            assertEquals("No drop-off", publishedDropOffLabel(response.itineraries[0].legs[1].fromDropOffType))
            assertEquals(null, publishedPickupLabel(response.itineraries[0].legs[1].fromPickupType))
            assertEquals(null, response.itineraries[0].legs[0].fromDropOffType)
            assertEquals(null, response.itineraries[0].legs[0].directionId)
            assertEquals("gtfs-rt-trip-update", response.itineraries[0].legs[1].provenance)
            assertEquals("Europe/Dublin", response.itineraries[0].legs[1].timeZone)
            assertEquals("1F6FEB", response.itineraries[0].legs[1].color)
            assertEquals("FFFFFF", response.itineraries[0].legs[1].textColor)
            assertEquals("Europe/Dublin", itineraryClockTimeZone(response.itineraries[0]))
            assertEquals(true, response.itineraries[0].legs[1].operatesOnServiceDate) // pragma: allowlist secret
            assertEquals(null, response.itineraries[0].legs[0].operatesOnServiceDate)
            assertEquals(null, response.itineraries[0].legs[0].fromPlatformCode)
            assertEquals(null, response.itineraries[0].legs[0].fromStopCode)
            assertEquals(null, response.itineraries[0].legs[0].toStopCode)
            assertEquals(null, response.itineraries[0].legs[0].headsign)
            assertEquals(null, response.itineraries[0].legs[0].provenance)
            assertEquals(null, response.itineraries[0].legs[0].timeZone)
            assertEquals(null, response.itineraries[0].legs[0].color)
            assertEquals(null, response.itineraries[0].legs[0].textColor)
            assertEquals("2026-12-19", response.itineraries[0].legs[1].serviceDate)
            assertEquals("aurora:aurora:harbour", response.itineraries[0].legs[1].toStopId)
            assertEquals("2026-12-19T09:00:00Z", response.itineraries[0].startTime)
            assertEquals(null, response.itineraries[0].estimatedEndTime)
            assertEquals(null, response.itineraries[0].estimatedDurationSeconds)
            assertEquals(0, response.itineraries[0].numberOfTransfers)
            assertTrue(response.itineraries[0].legs[0].geometry.isEmpty())
            assertEquals(2, response.itineraries[0].legs[1].geometry.size)
            assertEquals(53.3444, response.itineraries[0].legs[1].geometry[0].lat)
            assertEquals(-6.2597, response.itineraries[0].legs[1].geometry[0].lon)
            assertTrue(!response.itineraries[0].legs[1].geometryTruncated)
            assertEquals(null, response.itineraries[0].legs[0].sourceTimestamp)
        }

    @Test
    fun `itinerary estimated arrival passes through when published`() =
        runTest {
            val response =
                PlanJourneyUseCase(repository(HttpStatusCode.OK, DELAYED_ITINERARY_JSON))(DEMO_REQUEST)
                    .getOrThrow()
            assertEquals("2026-12-18T08:17:00Z", response.itineraries[0].estimatedEndTime)
            assertEquals(1020L, response.itineraries[0].estimatedDurationSeconds)
            assertEquals(840L, response.itineraries[0].durationSeconds)
            assertEquals("2026-12-18T08:14:00Z", response.itineraries[0].endTime)
            assertEquals(true, response.itineraries[0].estimatedMissesArriveBy)
            assertEquals("2024-12-16T16:00:00Z", response.itineraries[0].legs[0].sourceTimestamp)
            assertEquals("2024-12-16T16:00:30Z", response.itineraries[0].legs[0].receivedAt)
        }

    @Test
    fun `http errors surface status`() =
        runTest {
            val failure =
                PlanJourneyUseCase(repository(HttpStatusCode.BadRequest, "nope"))(DEMO_REQUEST)
                    .exceptionOrNull()
            val error = (failure as RepositoryException).error
            assertIs<AppError.Http>(error)
            assertEquals(400, error.status)
        }

    private fun repository(
        status: HttpStatusCode,
        body: String,
    ): KtorJourneyRepository = KtorJourneyRepository(mockClient(status, body))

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
        private val DEMO_REQUEST =
            JourneyPlanRequest(
                fromLat = 53.3444,
                fromLon = -6.2597,
                toLat = 53.3475,
                toLon = -6.25,
            )

        private val UNAVAILABLE_JSON =
            """
            {"status":"UNAVAILABLE","itineraries":[],"reason":"OTP disabled"}
            """.trimIndent()

        private val NO_ROUTE_JSON =
            """
            {
              "status":"NO_ROUTE",
              "itineraries":[],
              "reason":"OTP returned no itineraries for the requested OD/time."
            }
            """.trimIndent()

        private val DELAYED_ITINERARY_JSON =
            """
            {
              "status":"ITINERARIES",
              "itineraries":[
                {
                  "durationSeconds":840,
                  "startTime":"2026-12-18T08:00:00Z",
                  "endTime":"2026-12-18T08:14:00Z",
                  "estimatedEndTime":"2026-12-18T08:17:00Z",
                  "estimatedDurationSeconds":1020,
                  "estimatedMissesArriveBy":true,
                  "numberOfTransfers":0,
                  "legs":[
                    {"mode":"BUS","fromName":"College Green","toName":"Harbour","durationSeconds":840,"routeShortName":"B1","freshness":"LIVE_OPERATOR","delaySeconds":180,"estimatedEndTime":"2026-12-18T08:17:00Z","sourceTimestamp":"2024-12-16T16:00:00Z","receivedAt":"2024-12-16T16:00:30Z"}
                  ]
                }
              ]
            }
            """.trimIndent()

        private val ITINERARIES_JSON =
            """
            {
              "status":"ITINERARIES",
              "itineraries":[
                {
                  "durationSeconds":600,
                  "startTime":"2026-12-19T09:00:00Z",
                  "endTime":"2026-12-19T09:10:00Z",
                  "numberOfTransfers":0,
                  "legs":[
                    {"mode":"WALK","fromName":"Origin","toName":"Stop","durationSeconds":120},
                    {"mode":"BUS","fromName":"Stop","toName":"Harbour","durationSeconds":480,"routeShortName":"B1","routeId":"aurora:aurora:bus1","tripId":"aurora:aurora:bus1:sa:out","canonicalTripId":"xx-aurora.transit/schedules/aurora:bus1:sa:out","fromStopId":"aurora:aurora:college-green","toStopId":"aurora:aurora:harbour","startTime":"2026-12-19T09:02:00Z","endTime":"2026-12-19T09:10:00Z","serviceDate":"2026-12-19","freshness":"CANCELLED","fromPlatformCode":"CG1","fromStopCode":"SYN-CG","toStopCode":"SYN-HARBOUR","fromLat":53.3444,"fromLon":-6.2597,"toLat":53.3475,"toLon":-6.25,"fromCanonicalStopId":"xx-aurora.transit/schedules/aurora:college-green","toCanonicalStopId":"xx-aurora.transit/schedules/aurora:harbour","canonicalRouteId":"xx-aurora.transit/schedules/aurora:bus1","routeExternalId":"aurora:bus1","providerId":"xx-aurora.transit","feedId":"schedules","toStopHeadsign":"Harbour via Trinity (SYNTHETIC STOP)","fromArrivalTime":"09:00:00","fromDepartureTime":"09:00:00","toArrivalTime":"09:12:00","toDepartureTime":"09:14:00","fromPlannedArrivalAt":"2026-12-19T09:00:00Z","fromPlannedDepartureAt":"2026-12-19T09:02:00Z","toPlannedArrivalAt":"2026-12-19T09:12:00Z","toPlannedDepartureAt":"2026-12-19T09:14:00Z","intermediateStops":[{"id":"xx-aurora.transit/schedules/aurora:trinity","name":"Aurora Trinity Gate","stopSequence":2,"arrivalTime":"09:06:00","departureTime":"09:06:00","translatedStopName":"Geata na Tríonóide Aurora (SYNTHETIC)","stopHeadsign":"Harbour via Trinity (SYNTHETIC STOP)","delaySeconds":180,"freshness":"LIVE_OPERATOR","estimatedArrivalAt":"2026-12-19T09:09:00Z","estimatedDepartureAt":"2026-12-19T09:09:00Z","stopCode":"SYN-TRINITY","pickupType":0,"dropOffType":0,"timepoint":1,"plannedArrivalAt":"2026-12-19T09:06:00Z","plannedDepartureAt":"2026-12-19T09:06:00Z","lat":53.3439,"lon":-6.2546,"provenance":"gtfs-rt-trip-update","sourceTimestamp":"2024-12-16T16:00:00Z","receivedAt":"2024-12-16T16:00:30Z"}],"fromTranslatedStopName":"Coláiste Aurora (SYNTHETIC)","toTranslatedStopName":"Críochfort Cuain Aurora (SYNTHETIC)","headsign":"Harbour via Trinity","routeLongName":"College Green City Loop (SYNTHETIC)","provenance":"gtfs-rt-trip-update","timeZone":"Europe/Dublin","color":"1F6FEB","textColor":"FFFFFF","agencyName":"Aurora Transit (SYNTHETIC DEMO)","agencyUrl":"https://example.invalid/aurora","agencyLang":"en","tripShortName":"SYN-SA-OUT","directionId":0,"fromPickupType":0,"fromDropOffType":1,"toPickupType":0,"toDropOffType":0,"blockId":"SYN-BLOCK-B1","fromTimepoint":0,"toTimepoint":1,"wheelchairAccessible":1,"bikesAllowed":1,"serviceException":1,"serviceDays":["saturday"],"serviceStartDate":"2026-01-01","serviceEndDate":"2026-12-31","removedServiceDates":["2026-03-28"],"operatesOnServiceDate":true,"geometry":[{"lat":53.3444,"lon":-6.2597},{"lat":53.3475,"lon":-6.25}]}
                  ]
                }
              ]
            }
            """.trimIndent()
    }
}
