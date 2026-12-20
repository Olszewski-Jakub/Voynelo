package com.sethlen.voynelo.shared // pragma: allowlist secret

import com.sethlen.voynelo.shared.data.EpochClock // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.KtorScheduleRepository // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.RepositoryException // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.local.InMemoryScheduleCache // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.local.ScheduleCachePolicy // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.AppError // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.DeparturesQuery // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetNearbyStopsUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetRouteDetailUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetStopDetailUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetTripDetailUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetStopDeparturesUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.NearbyQuery // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.departureCountdownLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.nearbyNextDepartureLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedFreshnessLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedModeLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedAlertCauseLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedAlertEffectLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedVehicleStatusLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.departureCountdownMinutes // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.plannerLegCountdownMinutes // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.plannerIntermediateCountdownMinutes // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.parsePublishedInstantEpochMs // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ScheduleDataSource // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.SearchScheduleUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedPlatformLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedAgencyName // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedAgencyUrl // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedAgencyLang // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedTripShortName // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedBlockId // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedBlockIdLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedApproximateTimepointLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedWheelchairLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedBikesLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedServiceExceptionLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedServiceDayNames // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedServiceDates // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedServiceDateList // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedDistinctArrival // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.nearbyWheelchairLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.nearbyBikesLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.nearbyTripShortNameLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.nearbyAgencyNameLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.nearbyAgencyUrlLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.nearbyAgencyLangLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedStopCodeLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedTranslatedStopName // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedShapeDistanceText // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedStopHeadsignLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedPickupLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedDropOffLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.presentation.DeparturesUiState // pragma: allowlist secret
import com.sethlen.voynelo.shared.presentation.NearbyUiState // pragma: allowlist secret
import com.sethlen.voynelo.shared.presentation.loadDeparturesState // pragma: allowlist secret
import com.sethlen.voynelo.shared.presentation.loadNearbyState // pragma: allowlist secret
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

class ScheduleRepositoryTest {
    private val clock = EpochClock { 1_700_000_000_000L }

    @Test
    fun `nearby maps OpenAPI-shaped payload`() =
        runTest {
            val repo = repository(HttpStatusCode.OK, NEARBY_JSON)
            val fetch = repo.nearbyStops(DEMO_NEARBY_QUERY).getOrThrow()
            assertEquals(ScheduleDataSource.NETWORK, fetch.source)
            assertEquals("Aurora College Green", fetch.data.stops.first().name)
            assertEquals("SYN-CG", fetch.data.stops.first().stopCode)
            assertEquals("Coláiste Aurora (SYNTHETIC)", fetch.data.stops.first().translatedStopName)
            assertEquals("Coláiste Aurora", publishedTranslatedStopName("Aurora College Green", "Coláiste Aurora"))
            assertEquals(null, publishedTranslatedStopName("Aurora College Green", "Aurora College Green"))
            assertEquals(null, publishedTranslatedStopName("Aurora College Green", "  "))
            assertEquals("xx-aurora", fetch.data.stops.first().providerId)
            assertEquals("Europe/Dublin", fetch.data.stops.first().timeZone)
            assertEquals("aurora-snapshot", fetch.data.stops.first().snapshotId)
            assertEquals(
                "Europe/Dublin",
                com.sethlen.voynelo.shared.domain.nearbyTimeZoneLabel(fetch.data.stops.first()), // pragma: allowlist secret
            )
            assertEquals(null, fetch.data.stops.first().nextDeparture)
        }

    @Test
    fun `nearby next departure label stays honest when the board is missing`() {
        val stop =
            com.sethlen.voynelo.shared.domain.NearbyStop( // pragma: allowlist secret
                id = "xx-aurora/transit/aurora:college-green",
                externalId = "aurora:college-green",
                name = "Aurora College Green",
                distanceM = 12.5,
                providerId = "xx-aurora",
                feedId = "transit",
            )
        assertEquals("No remaining departure reported", com.sethlen.voynelo.shared.domain.nearbyNextDepartureLabel(stop)) // pragma: allowlist secret
        assertEquals(null, com.sethlen.voynelo.shared.domain.nearbyPlatformLabel(stop)) // pragma: allowlist secret
        assertEquals(null, com.sethlen.voynelo.shared.domain.nearbyTimeZoneLabel(stop)) // pragma: allowlist secret
        assertEquals(null, com.sethlen.voynelo.shared.domain.nearbyRouteLongNameLabel(stop)) // pragma: allowlist secret
        assertEquals(null, com.sethlen.voynelo.shared.domain.publishedRouteLongName("  ")) // pragma: allowlist secret
        assertEquals(
            "Europe/Dublin",
            com.sethlen.voynelo.shared.domain.nearbyTimeZoneLabel(stop.copy(timeZone = "Europe/Dublin")), // pragma: allowlist secret
        )
        assertEquals(
            "Platform CG1",
            com.sethlen.voynelo.shared.domain.nearbyPlatformLabel(stop.copy(platformCode = "CG1")), // pragma: allowlist secret
        )
        assertEquals(
            "Stop code: SYN-CG",
            com.sethlen.voynelo.shared.domain.publishedStopCodeLabel("SYN-CG"), // pragma: allowlist secret
        )
        assertEquals(null, com.sethlen.voynelo.shared.domain.publishedProvenanceLabel("  ")) // pragma: allowlist secret
        assertEquals(
            "Source gtfs-schedule",
            com.sethlen.voynelo.shared.domain.publishedProvenanceLabel("gtfs-schedule"), // pragma: allowlist secret
        )
        val withNext =
            stop.copy(
                nextDeparture =
                    com.sethlen.voynelo.shared.domain.NearbyNextDeparture( // pragma: allowlist secret
                        tripId = "trip",
                        routeId = "xx-aurora/transit/aurora:bus1",
                        routeShortName = "B1",
                        routeLongName = "College Green City Loop (SYNTHETIC)",
                        headsign = "Harbour Night Owl (>24:00)",
                        departureTime = "23:45:00",
                        departureTimeSeconds = 85500,
                        freshness = "SCHEDULED",
                        serviceDate = "2026-12-19",
                        timeZone = "Europe/Dublin",
                        minutesUntil = 12,
                        mode = "BUS",
                        platformCode = "CG1",
                        agencyName = "Aurora Transit (SYNTHETIC DEMO)",
                        agencyUrl = "https://example.invalid/aurora",
                        agencyLang = "en",
                        tripShortName = "SYN-OWL",
                        wheelchairAccessible = 1,
                        bikesAllowed = 1,
                    ),
            )
        assertEquals("Wheelchair accessible", nearbyWheelchairLabel(withNext))
        assertEquals("Bikes allowed", nearbyBikesLabel(withNext))
        assertEquals("CG1", withNext.nextDeparture?.platformCode)
        assertEquals("Aurora Transit (SYNTHETIC DEMO)", nearbyAgencyNameLabel(withNext))
        assertEquals("https://example.invalid/aurora", nearbyAgencyUrlLabel(withNext))
        assertEquals("en", nearbyAgencyLangLabel(withNext))
        assertEquals("SYN-OWL", nearbyTripShortNameLabel(withNext))
        assertEquals(
            "Platform CG1",
            com.sethlen.voynelo.shared.domain.nearbyPlatformLabel(withNext), // pragma: allowlist secret
        )
        assertEquals(
            "College Green City Loop (SYNTHETIC)",
            com.sethlen.voynelo.shared.domain.nearbyRouteLongNameLabel(withNext), // pragma: allowlist secret
        )
        assertEquals(
            "B1 · Bus · Harbour Night Owl (>24:00) · in 12 min · 23:45:00 · Scheduled",
            com.sethlen.voynelo.shared.domain.nearbyNextDepartureLabel(withNext), // pragma: allowlist secret
        )

        assertEquals("Scheduled", publishedFreshnessLabel("SCHEDULED"))
        assertEquals("Live (operator)", publishedFreshnessLabel("LIVE_OPERATOR"))
        assertEquals("CUSTOM", publishedFreshnessLabel("CUSTOM"))
        assertEquals("Bus", publishedModeLabel("BUS"))
        assertEquals("Walk", publishedModeLabel("walk"))
        assertEquals("CUSTOM", publishedModeLabel("CUSTOM"))
        assertEquals(null, publishedModeLabel(" "))
        assertEquals("Construction", publishedAlertCauseLabel("CONSTRUCTION"))
        assertEquals("Stop moved", publishedAlertEffectLabel("STOP_MOVED"))
        assertEquals("CUSTOM", publishedAlertCauseLabel("CUSTOM"))
        assertEquals(null, publishedAlertEffectLabel(" "))
        assertEquals("In transit", publishedVehicleStatusLabel("IN_TRANSIT_TO"))
        assertEquals("Stopped", publishedVehicleStatusLabel("stopped_at"))
        assertEquals("CUSTOM", publishedVehicleStatusLabel("CUSTOM"))
        assertEquals(null, publishedVehicleStatusLabel(" "))

        val timed =
            withNext.copy(
                nextDeparture =
                    withNext.nextDeparture?.copy(
                        plannedDepartureAt = "2026-12-19T23:45:00Z",
                        minutesUntil = 40,
                    ),
            )
        assertEquals(
            "B1 · Bus · Harbour Night Owl (>24:00) · in 12 min · 23:45:00 · Scheduled",
            nearbyNextDepartureLabel(timed, nowEpochMs = 1797723900000L - 12 * 60_000L),
        )
        assertEquals(
            "B1 · Bus · Harbour Night Owl (>24:00) · 23:45:00 · Scheduled",
            nearbyNextDepartureLabel(timed, nowEpochMs = 1797723900000L - 120 * 60_000L),
        )
        assertEquals(
            "B1 · Bus · Harbour Night Owl (>24:00) · 23:45:00 · Scheduled",
            nearbyNextDepartureLabel(withNext.copy(nextDeparture = withNext.nextDeparture?.copy(minutesUntil = 120))),
        )
        val delayed =
            withNext.copy(
                nextDeparture =
                    withNext.nextDeparture?.copy(
                        departureTime = "23:48:00",
                        freshness = "LIVE_OPERATOR",
                        delaySeconds = 180,
                    ),
            )
        assertEquals(
            "B1 · Bus · Harbour Night Owl (>24:00) · in 12 min · 23:48:00 · +3 min · Live (operator)",
            com.sethlen.voynelo.shared.domain.nearbyNextDepartureLabel(delayed), // pragma: allowlist secret
        )
        assertEquals(
            "08:03:00 · scheduled 08:00:00 · +3 min",
            com.sethlen.voynelo.shared.domain.departureBoardTimeLabel( // pragma: allowlist secret
                departureTime = "08:03:00",
                scheduledDepartureTime = "08:00:00",
                delaySeconds = 180,
            ),
        )
        assertEquals(
            "09:00:00",
            com.sethlen.voynelo.shared.domain.departureBoardTimeLabel( // pragma: allowlist secret
                departureTime = "09:00:00",
                scheduledDepartureTime = "09:00:00",
                delaySeconds = null,
            ),
        )
        val nightOwl = parsePublishedInstantEpochMs("2026-12-19T23:45:00Z")
        assertEquals(1797723900000L, nightOwl)
        assertEquals(
            12,
            departureCountdownMinutes(
                freshness = "SCHEDULED",
                plannedDepartureAt = "2026-12-19T23:45:00Z",
                estimatedDepartureAt = null,
                nowEpochMs = 1797723900000L - 12 * 60_000L,
            ),
        )
        assertEquals(
            3,
            departureCountdownMinutes(
                freshness = "LIVE_OPERATOR",
                plannedDepartureAt = "2026-12-18T08:00:00Z",
                estimatedDepartureAt = "2026-12-18T08:03:00Z",
                nowEpochMs = 1797580980000L - 3 * 60_000L,
            ),
        )
        assertEquals(
            null,
            departureCountdownMinutes(
                freshness = "CANCELLED",
                plannedDepartureAt = "2026-12-19T23:45:00Z",
                estimatedDepartureAt = null,
                nowEpochMs = 1797723900000L - 12 * 60_000L,
            ),
        )
        assertEquals(
            null,
            departureCountdownMinutes(
                freshness = "SCHEDULED",
                plannedDepartureAt = "2026-12-19T23:45:00Z",
                estimatedDepartureAt = null,
                nowEpochMs = 1797723900000L - 120 * 60_000L,
            ),
        )
        assertEquals(
            3,
            plannerLegCountdownMinutes(
                mode = "BUS",
                freshness = "LIVE_OPERATOR",
                estimatedStartTime = "2026-12-18T08:03:00Z",
                plannedDepartureAt = "2026-12-18T08:00:00Z",
                startTime = "2026-12-18T08:00:00Z",
                nowEpochMs = 1797580980000L - 3 * 60_000L,
            ),
        )
        assertEquals(
            null,
            plannerLegCountdownMinutes(
                mode = "WALK",
                freshness = null,
                estimatedStartTime = null,
                plannedDepartureAt = null,
                startTime = "2026-12-19T23:45:00Z",
                nowEpochMs = 1797723900000L - 12 * 60_000L,
            ),
        )
        assertEquals(
            null,
            plannerLegCountdownMinutes(
                mode = "BUS",
                freshness = "CANCELLED",
                estimatedStartTime = null,
                plannedDepartureAt = "2026-12-19T09:00:00Z",
                startTime = "2026-12-19T09:00:00Z",
                nowEpochMs = 1797670800000L - 10 * 60_000L,
            ),
        )
        assertEquals(
            null,
            plannerLegCountdownMinutes(
                mode = "BUS",
                freshness = "LIVE_OPERATOR",
                estimatedStartTime = "2026-12-18T08:03:00Z",
                plannedDepartureAt = "2026-12-18T08:00:00Z",
                startTime = "2026-12-18T08:00:00Z",
                nowEpochMs = 1797723900000L,
            ),
        )
        assertEquals(
            20,
            plannerIntermediateCountdownMinutes(
                freshness = "SCHEDULED",
                estimatedDepartureAt = null,
                estimatedArrivalAt = null,
                plannedDepartureAt = "2026-12-20T00:05:00Z",
                plannedArrivalAt = "2026-12-20T00:05:00Z",
                nowEpochMs = 1797725100000L - 20 * 60_000L,
            ),
        )
        assertEquals(
            null,
            plannerIntermediateCountdownMinutes(
                freshness = "CANCELLED",
                estimatedDepartureAt = null,
                estimatedArrivalAt = null,
                plannedDepartureAt = "2026-12-19T09:06:00Z",
                plannedArrivalAt = "2026-12-19T09:06:00Z",
                nowEpochMs = 1797671160000L - 10 * 60_000L,
            ),
        )
        assertEquals(null, parsePublishedInstantEpochMs("not-an-instant"))
        assertEquals("in 12 min", departureCountdownLabel(12))
        assertEquals("due", departureCountdownLabel(0))
        val cancelled =
            withNext.copy(
                nextDeparture =
                    withNext.nextDeparture?.copy(
                        departureTime = "09:00:00",
                        freshness = "CANCELLED",
                        minutesUntil = 8,
                    ),
            )
        assertEquals(
            "B1 · Bus · Harbour Night Owl (>24:00) · cancelled · 09:00:00 · Cancelled",
            com.sethlen.voynelo.shared.domain.nearbyNextDepartureLabel(cancelled), // pragma: allowlist secret
        )
        assertEquals(
            "Cancelled · scheduled 09:00:00",
            com.sethlen.voynelo.shared.domain.departureBoardTimeLabel( // pragma: allowlist secret
                departureTime = "09:00:00",
                scheduledDepartureTime = "09:00:00",
                delaySeconds = null,
                freshness = "CANCELLED",
            ),
        )
    }

    @Test
    fun `nearby falls back to cache when the payload cannot be read`() =
        runTest {
            val cache = InMemoryScheduleCache()
            val seeded =
                KtorScheduleRepository(mockClient(HttpStatusCode.OK, NEARBY_JSON), cache, clock)
                    .nearbyStops(DEMO_NEARBY_QUERY)
                    .getOrThrow()
            assertEquals(ScheduleDataSource.NETWORK, seeded.source)

            val cached =
                KtorScheduleRepository(mockClient(HttpStatusCode.OK, "{"), cache, clock)
                    .nearbyStops(DEMO_NEARBY_QUERY)
                    .getOrThrow()
            assertEquals(ScheduleDataSource.CACHE, cached.source)
            assertEquals("Aurora College Green", cached.data.stops.first().name)
            assertEquals("aurora-snapshot", cached.data.stops.first().snapshotId)
            assertEquals(seeded.fetchedAtEpochMs, cached.fetchedAtEpochMs)

            val missing =
                KtorScheduleRepository(
                    mockClient(HttpStatusCode.OK, "{"),
                    InMemoryScheduleCache(),
                    clock,
                ).nearbyStops(DEMO_NEARBY_QUERY)
            assertTrue(missing.isFailure)
        }

    @Test
    fun `nearby falls back to last-fetched cache on network failure`() =
        runTest {
            val cache = InMemoryScheduleCache()
            val okClient = mockClient(HttpStatusCode.OK, NEARBY_JSON)
            val seeded = KtorScheduleRepository(okClient, cache, clock).nearbyStops(DEMO_NEARBY_QUERY).getOrThrow()
            assertEquals(ScheduleDataSource.NETWORK, seeded.source)

            val failClient = mockClient(HttpStatusCode.BadGateway, "down")
            val cached =
                KtorScheduleRepository(failClient, cache, clock).nearbyStops(DEMO_NEARBY_QUERY).getOrThrow()
            assertEquals(ScheduleDataSource.CACHE, cached.source)
            assertEquals("Aurora College Green", cached.data.stops.first().name)
        }

    @Test
    fun `search maps stops and routes`() =
        runTest {
            val result =
                SearchScheduleUseCase(repository(HttpStatusCode.OK, SEARCH_JSON))("B1")
            val search = result.getOrThrow()
            assertEquals("B1", search.query)
            assertEquals(1, search.routes.size)
            assertEquals("B1", search.routes.first().shortName)
            assertEquals("CG1", search.stops.first().platformCode)
            assertEquals("SYN-CG", search.stops.first().stopCode)
            assertEquals("Stop code: SYN-CG", publishedStopCodeLabel(search.stops.first().stopCode))
            assertEquals("Europe/Dublin", search.stops.first().timeZone)
            assertEquals("Europe/Dublin", search.routes.first().timeZone)
            assertEquals("1F6FEB", search.routes.first().color)
            assertEquals("FFFFFF", search.routes.first().textColor)
            assertEquals("Aurora Transit (SYNTHETIC DEMO)", search.routes.first().agencyName)
            assertEquals("https://example.invalid/aurora", search.routes.first().agencyUrl)
            assertEquals("https://example.invalid/aurora", publishedAgencyUrl(search.routes.first().agencyUrl))
            assertEquals("en", search.routes.first().agencyLang)
            assertEquals("en", publishedAgencyLang(search.routes.first().agencyLang))
            assertEquals("aurora:college-green", search.stops.first().externalId)
            assertEquals("aurora:bus1", search.routes.first().externalId)
            assertEquals("aurora-snapshot", search.stops.first().snapshotId)
            assertEquals("aurora-snapshot", search.routes.first().snapshotId)
            assertEquals("Platform CG1", publishedPlatformLabel(search.stops.first().platformCode))
            assertEquals(false, search.stopsTruncated) // pragma: allowlist secret
            assertEquals(false, search.routesTruncated) // pragma: allowlist secret
        }

    @Test
    fun `default search requests one hundred matches and keeps truncation flags`() =
        runTest {
            var requestedLimit: String? = null
            var requestedStopOffset: String? = null
            var requestedRouteOffset: String? = null
            val engine =
                MockEngine { request ->
                    requestedLimit = request.url.parameters["limit"]
                    requestedStopOffset = request.url.parameters["stopOffset"]
                    requestedRouteOffset = request.url.parameters["routeOffset"]
                    respond(
                        content = SEARCH_TRUNCATED_JSON,
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, "application/json"),
                    )
                }
            val client =
                HttpClient(engine) {
                    install(ContentNegotiation) {
                        json(Json { ignoreUnknownKeys = true })
                    }
                }
            val search =
                SearchScheduleUseCase(
                    KtorScheduleRepository(client, InMemoryScheduleCache(), clock),
                )("Harbour").getOrThrow()
            assertEquals("100", requestedLimit)
            assertEquals("0", requestedStopOffset)
            assertEquals("0", requestedRouteOffset)
            assertEquals(true, search.stopsTruncated)
            assertEquals(true, search.routesTruncated)
        }

    @Test
    fun `search page requests the next stop and route offsets`() =
        runTest {
            var requestedStopOffset: String? = null
            var requestedRouteOffset: String? = null
            val engine =
                MockEngine { request ->
                    requestedStopOffset = request.url.parameters["stopOffset"]
                    requestedRouteOffset = request.url.parameters["routeOffset"]
                    respond(
                        content = SEARCH_TRUNCATED_JSON,
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, "application/json"),
                    )
                }
            val client =
                HttpClient(engine) {
                    install(ContentNegotiation) {
                        json(Json { ignoreUnknownKeys = true })
                    }
                }
            SearchScheduleUseCase(
                KtorScheduleRepository(client, InMemoryScheduleCache(), clock),
            )("Harbour", stopOffset = 1, routeOffset = 1).getOrThrow()
            assertEquals("1", requestedStopOffset)
            assertEquals("1", requestedRouteOffset)
        }

    @Test
    fun `search falls back to cache when offline`() =
        runTest {
            val cache = InMemoryScheduleCache()
            val seeded =
                KtorScheduleRepository(mockClient(HttpStatusCode.OK, SEARCH_JSON), cache, clock)
                    .searchFetch("B1")
                    .getOrThrow()
            assertEquals(ScheduleDataSource.NETWORK, seeded.source)
            assertEquals("B1", seeded.data.routes.first().shortName)
            assertEquals(clock.now(), seeded.fetchedAtEpochMs)

            val cached =
                KtorScheduleRepository(
                    mockClient(HttpStatusCode.ServiceUnavailable, "down"),
                    cache,
                    clock,
                ).searchFetch("B1").getOrThrow()
            assertEquals(ScheduleDataSource.CACHE, cached.source)
            assertEquals("B1", cached.data.routes.first().shortName)
            assertEquals("aurora-snapshot", cached.data.stops.first().snapshotId)
            assertEquals("aurora-snapshot", cached.data.routes.first().snapshotId)
            assertEquals(seeded.fetchedAtEpochMs, cached.fetchedAtEpochMs)

            val otherPage =
                KtorScheduleRepository(
                    mockClient(HttpStatusCode.ServiceUnavailable, "down"),
                    cache,
                    clock,
                ).searchFetch("B1", stopOffset = 1)
            assertTrue(otherPage.isFailure)
        }

    @Test
    fun `route detail maps snapshot id as string`() =
        runTest {
            val route =
                GetRouteDetailUseCase(repository(HttpStatusCode.OK, ROUTE_JSON))(
                    "xx-aurora",
                    "transit",
                    "aurora:bus1",
                ).getOrThrow()
            assertEquals("aurora:bus1", route.externalId)
            assertEquals("11111111-1111-1111-1111-111111111111", route.snapshotId)
            assertEquals(0, route.directions.size)
            assertEquals("Aurora Transit (SYNTHETIC DEMO)", route.agencyName)
            assertEquals("https://example.invalid/aurora", route.agencyUrl)
            assertEquals("https://example.invalid/aurora", publishedAgencyUrl(route.agencyUrl))
            assertEquals("en", route.agencyLang)
            assertEquals("en", publishedAgencyLang(route.agencyLang))
            assertEquals(null, publishedAgencyLang("  "))
            assertEquals(null, publishedAgencyLang("en IE"))
            assertEquals(null, publishedAgencyName("  "))
            assertEquals(null, publishedAgencyUrl("  "))
            assertEquals(null, publishedAgencyUrl("javascript:alert(1)"))
            assertEquals(null, publishedAgencyUrl("ftp://example.invalid/aurora"))
        }

    @Test
    fun `route detail maps published stop sequence and shape`() =
        runTest {
            val route =
                GetRouteDetailUseCase(repository(HttpStatusCode.OK, ROUTE_DIRECTIONS_JSON))(
                    "xx-aurora",
                    "transit",
                    "aurora:bus1",
                ).getOrThrow()
            assertEquals("BUS", route.mode)
            assertEquals(1, route.directions.size)
            assertEquals("2026-12-18", route.serviceDate)
            assertEquals("Europe/Dublin", route.timeZone)
            assertEquals("Harbour via Trinity", route.directions.first().headsign)
            assertEquals("SYN-WD-OUT", route.directions.first().tripShortName)
            assertEquals(1, route.directions.first().wheelchairAccessible)
            assertEquals(1, route.directions.first().bikesAllowed)
            assertEquals("Wheelchair accessible", publishedWheelchairLabel(1))
            assertEquals("Not wheelchair accessible", publishedWheelchairLabel(2))
            assertEquals(null, publishedWheelchairLabel(0))
            assertEquals(null, publishedWheelchairLabel(9))
            assertEquals("Bikes allowed", publishedBikesLabel(1))
            assertEquals("Bikes not allowed", publishedBikesLabel(2))
            assertEquals(null, publishedBikesLabel(0))
            assertEquals(null, publishedTripShortName("  "))
            assertEquals("08:00:00", route.directions.first().stops.first().departureTime)
            assertEquals("2026-12-18T08:00:00Z", route.directions.first().stops.first().plannedDepartureAt)
            assertEquals("Europe/Dublin", route.directions.first().stops.first().timeZone)
            assertEquals("Harbour via Trinity (SYNTHETIC STOP)", route.directions.first().stops.first().stopHeadsign)
            assertEquals(0, route.directions.first().stops.first().pickupType)
            assertEquals(1, route.directions.first().stops.first().dropOffType)
            assertEquals(
                "Stop headsign: Harbour via Trinity (SYNTHETIC STOP)",
                publishedStopHeadsignLabel(route.directions.first().stops.first().stopHeadsign),
            )
            assertEquals(null, publishedPickupLabel(route.directions.first().stops.first().pickupType))
            assertEquals("No drop-off", publishedDropOffLabel(route.directions.first().stops.first().dropOffType))
            assertEquals("No pickup", publishedPickupLabel(1))
            assertEquals(null, publishedDropOffLabel(0))
            assertEquals(null, publishedStopHeadsignLabel("  "))
            assertEquals("SCHEDULED", route.directions.first().stops.first().freshness)
            assertEquals("gtfs-schedule", route.directions.first().stops.first().provenance)
            assertEquals(true, route.directions.first().operatesOnServiceDate)
            assertEquals(2, route.directions.first().serviceException)
            assertEquals("Removed by calendar exception", publishedServiceExceptionLabel(2))
            assertEquals(listOf("monday", "tuesday", "wednesday", "thursday", "friday", "funday"), route.directions.first().serviceDays)
            assertEquals("Monday, Tuesday, Wednesday, Thursday, Friday", publishedServiceDayNames(route.directions.first().serviceDays))
            assertEquals("2026-01-01" to "2026-12-31", publishedServiceDates(route.directions.first().serviceStartDate, route.directions.first().serviceEndDate))
            assertEquals("2026-12-25", publishedServiceDateList(route.directions.first().removedServiceDates))
            assertEquals("2026-12-25", publishedServiceDateList(listOf("2026-12-25", "  ")))
            assertEquals(null, publishedServiceDateList(listOf("  ")))
            assertEquals(null, publishedServiceDayNames(listOf("funday")))
            assertEquals(null, publishedServiceDates("2026-01-01", " "))
            assertEquals("Added by calendar exception", publishedServiceExceptionLabel(1))
            assertEquals(null, publishedServiceExceptionLabel(0))
            assertEquals("Aurora College Green", route.directions.first().stops.first().name)
            assertEquals(2, route.directions.first().shape.size)
            assertEquals(53.34440, route.directions.first().shape.first().lat)
            assertEquals(0.0, route.directions.first().shape.first().shapeDistTraveled)
            assertEquals(900.0, route.directions.first().shape.last().shapeDistTraveled)
            assertEquals("900", publishedShapeDistanceText(route.directions.first().shape.last().shapeDistTraveled))
            assertEquals(null, publishedShapeDistanceText(-1.0))
        }

    @Test
    fun `route detail sends the requested service date`() =
        runTest {
            var seen: String? = "unset"
            val engine =
                MockEngine { request ->
                    seen = request.url.parameters["serviceDate"]
                    respond(
                        content = ROUTE_DIRECTIONS_JSON,
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, "application/json"),
                    )
                }
            val client =
                HttpClient(engine) {
                    install(ContentNegotiation) {
                        json(Json { ignoreUnknownKeys = true })
                    }
                }
            val route =
                GetRouteDetailUseCase(
                    KtorScheduleRepository(client, InMemoryScheduleCache(), clock),
                )(
                    "xx-aurora",
                    "transit",
                    "aurora:bus1",
                    "2026-12-18",
                ).getOrThrow()
            assertEquals("2026-12-18", seen)
            assertEquals("2026-12-18", route.serviceDate)
        }

    @Test
    fun `route detail sends the requested direction and shape offsets`() =
        runTest {
            var directionOffset: String? = "unset"
            var shapeOffset: String? = "unset"
            var stopOffset: String? = "unset"
            val engine =
                MockEngine { request ->
                    directionOffset = request.url.parameters["directionOffset"]
                    shapeOffset = request.url.parameters["shapeOffset"]
                    stopOffset = request.url.parameters["stopOffset"]
                    respond(
                        content = ROUTE_DIRECTIONS_JSON,
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, "application/json"),
                    )
                }
            val client =
                HttpClient(engine) {
                    install(ContentNegotiation) {
                        json(Json { ignoreUnknownKeys = true })
                    }
                }
            GetRouteDetailUseCase(
                KtorScheduleRepository(client, InMemoryScheduleCache(), clock),
            )(
                "xx-aurora",
                "transit",
                "aurora:bus1",
                "2026-12-18",
                1,
                1,
                1,
            ).getOrThrow()
            assertEquals("1", directionOffset)
            assertEquals("1", shapeOffset)
            assertEquals("1", stopOffset)
        }

    @Test
    fun `trip detail sends the requested service date`() =
        runTest {
            var seen: String? = "unset"
            val engine =
                MockEngine { request ->
                    seen = request.url.parameters["serviceDate"]
                    respond(
                        content = TRIP_JSON,
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, "application/json"),
                    )
                }
            val client =
                HttpClient(engine) {
                    install(ContentNegotiation) {
                        json(Json { ignoreUnknownKeys = true })
                    }
                }
            val trip =
                GetTripDetailUseCase(
                    KtorScheduleRepository(client, InMemoryScheduleCache(), clock),
                )(
                    "xx-aurora",
                    "transit",
                    "aurora:bus1:owl:out",
                    "2026-12-18",
                ).getOrThrow()
            assertEquals("2026-12-18", seen)
            assertEquals("2026-12-19", trip.serviceDate)
        }

    @Test
    fun `trip detail sends the requested stop offset`() =
        runTest {
            var seen: String? = "unset"
            val engine =
                MockEngine { request ->
                    seen = request.url.parameters["stopOffset"]
                    respond(
                        content = TRIP_JSON,
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, "application/json"),
                    )
                }
            val client =
                HttpClient(engine) {
                    install(ContentNegotiation) {
                        json(Json { ignoreUnknownKeys = true })
                    }
                }
            GetTripDetailUseCase(
                KtorScheduleRepository(client, InMemoryScheduleCache(), clock),
            )(
                "xx-aurora",
                "transit",
                "aurora:bus1:owl:out",
                "2026-12-18",
                1,
            ).getOrThrow()
            assertEquals("1", seen)
        }

    @Test
    fun `trip detail maps published stop times and overnight hours`() =
        runTest {
            val trip =
                GetTripDetailUseCase(repository(HttpStatusCode.OK, TRIP_JSON))(
                    "xx-aurora",
                    "transit",
                    "aurora:bus1:owl:out",
                ).getOrThrow()
            assertEquals("Harbour Night Owl (>24:00)", trip.headsign)
            assertEquals("xx-aurora/transit/aurora:bus1", trip.routeId)
            assertEquals("aurora:bus1", trip.routeExternalId)
            assertEquals("Harbour Loop", trip.routeLongName)
            assertEquals(0, trip.directionId)
            assertEquals("SYN-OWL", trip.tripShortName)
            assertEquals("SYN-BLOCK-B1", trip.blockId)
            assertEquals(1, trip.wheelchairAccessible)
            assertEquals(1, trip.bikesAllowed)
            assertEquals(0, trip.stopTimes.last().timepoint)
            assertEquals("BUS", trip.mode)
            assertEquals("1F6FEB", trip.color)
            assertEquals("FFFFFF", trip.textColor)
            assertEquals("aurora", trip.agencyId)
            assertEquals("Aurora Transit (SYNTHETIC DEMO)", trip.agencyName)
            assertEquals("https://example.invalid/aurora", trip.agencyUrl)
            assertEquals("en", trip.agencyLang)
            assertEquals("2026-12-19", trip.serviceDate)
            assertEquals(true, trip.operatesOnServiceDate)
            assertEquals(1, trip.serviceException)
            assertEquals("Monday, Tuesday, Wednesday, Thursday, Friday, Saturday", publishedServiceDayNames(trip.serviceDays))
            assertEquals("2026-01-01" to "2026-12-31", publishedServiceDates(trip.serviceStartDate, trip.serviceEndDate))
            assertEquals("2026-03-28", publishedServiceDateList(trip.addedServiceDates))
            assertEquals(null, publishedServiceDateList(trip.removedServiceDates))
            assertEquals("25:15:00", trip.stopTimes.last().departureTime)
            assertEquals(null, publishedDistinctArrival(trip.stopTimes.first().arrivalTime, trip.stopTimes.first().departureTime))
            assertEquals("06:39:30", publishedDistinctArrival("06:39:30", "06:42:30"))
            assertEquals(null, publishedDistinctArrival("  ", "06:42:30"))
            assertEquals(null, publishedDistinctArrival("06:39:30", null))
            assertEquals("2026-12-20T01:15:00Z", trip.stopTimes.last().plannedDepartureAt)
            assertEquals("gtfs-schedule", trip.stopTimes.first().provenance)
            assertEquals("Europe/Dublin", trip.stopTimes.first().timeZone)
            assertEquals(0, trip.stopTimes.first().pickupType)
            assertEquals(1, trip.stopTimes.last().pickupType)
            assertEquals("No pickup", publishedPickupLabel(trip.stopTimes.last().pickupType))
            assertEquals(null, trip.stopTimes.first().sourceTimestamp)
            assertEquals(
                "Source gtfs-schedule",
                com.sethlen.voynelo.shared.domain.publishedProvenanceLabel(trip.stopTimes.first().provenance), // pragma: allowlist secret
            )
            assertEquals(2, trip.shape.size)
            assertEquals(0.0, trip.shape.first().shapeDistTraveled)
            assertEquals(null, trip.shape.last().shapeDistTraveled)
            assertEquals(null, publishedShapeDistanceText(trip.shape.last().shapeDistTraveled))
            assertEquals("SCHEDULED", trip.freshness)
        }

    @Test
    fun `stop detail maps published fields and serving routes`() =
        runTest {
            val stop =
                GetStopDetailUseCase(repository(HttpStatusCode.OK, STOP_JSON))(
                    "xx-aurora",
                    "transit",
                    "aurora:college-green",
                ).getOrThrow()
            assertEquals("Aurora College Green", stop.name)
            assertEquals("Europe/Dublin", stop.timeZone)
            assertEquals("aurora-snapshot", stop.snapshotId)
            assertEquals(53.34440, stop.lat)
            assertEquals("aurora:bus1", stop.routes.first().externalId)
            assertEquals("xx-aurora", stop.routes.first().providerId)
            assertEquals("transit", stop.routes.first().feedId)
            assertEquals("B1", stop.routes.first().shortName)
            assertEquals("BUS", stop.routes.first().mode)
            assertEquals("Europe/Dublin", stop.routes.first().timeZone)
            assertEquals("1F6FEB", stop.routes.first().color)
            assertEquals("FFFFFF", stop.routes.first().textColor)
            assertEquals("Aurora Transit (SYNTHETIC DEMO)", stop.routes.first().agencyName)
            assertEquals("https://example.invalid/aurora", stop.routes.first().agencyUrl)
            assertEquals("en", stop.routes.first().agencyLang)
            assertEquals("en", publishedAgencyLang(stop.routes.first().agencyLang))
            assertEquals(false, stop.routesTruncated) // pragma: allowlist secret
        }


    @Test
    fun `stop detail sends the requested route offset`() =
        runTest {
            var seen: String? = "unset"
            val engine =
                MockEngine { request ->
                    seen = request.url.parameters["routeOffset"]
                    respond(
                        content = STOP_JSON,
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, "application/json"),
                    )
                }
            val client =
                HttpClient(engine) {
                    install(ContentNegotiation) {
                        json(Json { ignoreUnknownKeys = true })
                    }
                }
            GetStopDetailUseCase(
                KtorScheduleRepository(client, InMemoryScheduleCache(), clock),
            )(
                "xx-aurora",
                "transit",
                "aurora:college-green",
                1,
            ).getOrThrow()
            assertEquals("1", seen)
        }

    @Test
    fun `stop detail maps 404 to NotFound`() =
        runTest {
            val result =
                GetStopDetailUseCase(repository(HttpStatusCode.NotFound, "missing"))(
                    "xx-aurora",
                    "transit",
                    "missing",
                )
            val error = (result.exceptionOrNull() as RepositoryException).error
            assertIs<AppError.NotFound>(error)
        }

    @Test
    fun `route detail maps 404 to NotFound`() =
        runTest {
            val result =
                GetRouteDetailUseCase(repository(HttpStatusCode.NotFound, "missing"))(
                    "xx-aurora",
                    "transit",
                    "missing",
                )
            val error = (result.exceptionOrNull() as RepositoryException).error
            assertIs<AppError.NotFound>(error)
        }

    @Test
    fun `departures preserve overnight GTFS time beyond 24h`() =
        runTest {
            val fetch =
                GetStopDeparturesUseCase(repository(HttpStatusCode.OK, DEPARTURES_JSON))(
                    DEMO_DEPARTURES_QUERY,
                ).getOrThrow()
            assertEquals(ScheduleDataSource.NETWORK, fetch.source)
            assertTrue(fetch.data.departures.any { it.departureTime == "25:15:00" })
            assertEquals("SCHEDULED", fetch.data.freshness)
            assertEquals("aurora:harbour", fetch.data.externalId)
            assertEquals("aurora-snapshot", fetch.data.snapshotId)
            assertEquals("xx-aurora", fetch.data.providerId)
            assertEquals("transit", fetch.data.feedId)
            assertEquals("Aurora Transit (SYNTHETIC DEMO)", fetch.data.departures.first().agencyName)
            assertEquals("https://example.invalid/aurora", fetch.data.departures.first().agencyUrl)
            assertEquals("en", fetch.data.departures.first().agencyLang)
            assertEquals("en", publishedAgencyLang(fetch.data.departures.first().agencyLang))
            assertEquals(listOf("monday", "tuesday", "wednesday", "thursday", "friday", "saturday"), fetch.data.departures.first().serviceDays)
            assertEquals("Monday, Tuesday, Wednesday, Thursday, Friday, Saturday", publishedServiceDayNames(fetch.data.departures.first().serviceDays))
            assertEquals("2026-01-01" to "2026-12-31", publishedServiceDates(fetch.data.departures.first().serviceStartDate, fetch.data.departures.first().serviceEndDate))
            assertEquals("2026-03-28", publishedServiceDateList(fetch.data.departures.first().removedServiceDates))
            assertEquals(null, fetch.data.departures.first().addedServiceDates)
            assertEquals("SYN-OWL", fetch.data.departures.first().tripShortName)
            assertEquals("SYN-BLOCK-B1", fetch.data.departures.first().blockId)
            assertEquals(1, fetch.data.departures.first().timepoint)
            assertEquals(1, fetch.data.departures.first().wheelchairAccessible)
            assertEquals(1, fetch.data.departures.first().bikesAllowed)
            assertEquals("Wheelchair accessible", publishedWheelchairLabel(fetch.data.departures.first().wheelchairAccessible))
            assertEquals("Bikes allowed", publishedBikesLabel(fetch.data.departures.first().bikesAllowed))
            assertEquals(null, publishedBlockId("  "))
            assertEquals("Block SYN-BLOCK-B1", publishedBlockIdLabel("SYN-BLOCK-B1"))
            assertEquals("Approximate time", publishedApproximateTimepointLabel(0))
            assertEquals(null, publishedApproximateTimepointLabel(1))
            assertEquals(null, publishedApproximateTimepointLabel(9))
            assertEquals(0, fetch.data.departures.first().directionId)
            assertEquals(1, fetch.data.departures.first().dropOffType)
            assertEquals("Harbour via Trinity (SYNTHETIC STOP)", fetch.data.departures.first().stopHeadsign)
            assertEquals("No drop-off", publishedDropOffLabel(fetch.data.departures.first().dropOffType))
            assertEquals(null, fetch.data.departures.first().pickupType)
            assertEquals(null, publishedPickupLabel(fetch.data.departures.first().pickupType))
            assertEquals("Pickup by phone", publishedPickupLabel(2))
        }

    @Test
    fun `departures decode official delay and scheduled time`() =
        runTest {
            val json =
                """
                {
                  "stopId": "xx-aurora/transit/aurora:college-green",
                  "stopName": "Aurora College Green",
                  "serviceDate": "2026-03-16",
                  "timeZone": "Europe/Dublin",
                  "freshness": "LIVE_OPERATOR",
                  "platformCode": "CG1",
                  "stopCode": "SYN-CG",
                  "departures": [
                    {
                      "tripId": "xx-aurora/transit/aurora:bus1:wd:out",
                      "routeId": "xx-aurora/transit/aurora:bus1",
                      "routeShortName": "B1",
                      "headsign": "Harbour via Trinity",
                      "departureTime": "08:03:00",
                      "departureTimeSeconds": 28980,
                      "stopSequence": 1,
                      "serviceId": "weekday",
                      "freshness": "LIVE_OPERATOR",
                      "delaySeconds": 180,
                      "scheduledDepartureTime": "08:00:00",
                      "scheduledDepartureTimeSeconds": 28800,
                      "provenance": "gtfs-rt-trip-update",
                      "plannedDepartureAt": "2026-03-16T08:00:00Z",
                      "estimatedDepartureAt": "2026-03-16T08:03:00Z",
                      "platformCode": "CG1",
                      "stopCode": "SYN-CG",
                      "timeZone": "Europe/Dublin",
                      "sourceTimestamp": "2024-12-16T16:00:00Z",
                      "receivedAt": "2024-12-16T16:00:30Z"
                    }
                  ]
                }
                """.trimIndent()
            val fetch =
                GetStopDeparturesUseCase(repository(HttpStatusCode.OK, json))(
                    DEMO_DEPARTURES_QUERY,
                ).getOrThrow()
            val row = fetch.data.departures.single()
            assertEquals(180, row.delaySeconds)
            assertEquals("08:00:00", row.scheduledDepartureTime)
            assertEquals("gtfs-rt-trip-update", row.provenance)
            assertEquals("CG1", fetch.data.platformCode)
            assertEquals("CG1", row.platformCode)
            assertEquals("Platform CG1", publishedPlatformLabel(row.platformCode))
            assertEquals("SYN-CG", fetch.data.stopCode)
            assertEquals("SYN-CG", row.stopCode)
            assertEquals("Stop code: SYN-CG", publishedStopCodeLabel(row.stopCode))
            assertEquals("2026-03-16T08:00:00Z", row.plannedDepartureAt)
            assertEquals("2026-03-16T08:03:00Z", row.estimatedDepartureAt)
            assertEquals("Europe/Dublin", row.timeZone)
            assertEquals("2024-12-16T16:00:00Z", row.sourceTimestamp)
            assertEquals("2024-12-16T16:00:30Z", row.receivedAt)
            assertEquals(
                "Planned 2026-03-16T08:00:00Z · estimated 2026-03-16T08:03:00Z",
                com.sethlen.voynelo.shared.domain.departureInstantCaption( // pragma: allowlist secret
                    row.plannedDepartureAt,
                    row.estimatedDepartureAt,
                ),
            )
            assertEquals(
                null,
                com.sethlen.voynelo.shared.domain.departureInstantCaption(null, null), // pragma: allowlist secret
            )
            assertEquals(
                "08:03:00 · scheduled 08:00:00 · +3 min",
                com.sethlen.voynelo.shared.domain.departureBoardTimeLabel( // pragma: allowlist secret
                    row.departureTime,
                    row.scheduledDepartureTime,
                    row.delaySeconds,
                ),
            )
        }

    @Test
    fun `departures fall back to cache when the payload cannot be read`() =
        runTest {
            val cache = InMemoryScheduleCache()
            val seeded =
                KtorScheduleRepository(mockClient(HttpStatusCode.OK, DEPARTURES_JSON), cache, clock)
                    .stopDepartures(DEMO_DEPARTURES_QUERY)
                    .getOrThrow()
            assertEquals(ScheduleDataSource.NETWORK, seeded.source)

            val cached =
                KtorScheduleRepository(mockClient(HttpStatusCode.OK, "{"), cache, clock)
                    .stopDepartures(DEMO_DEPARTURES_QUERY)
                    .getOrThrow()
            assertEquals(ScheduleDataSource.CACHE, cached.source)
            assertEquals("Aurora Harbour", cached.data.stopName)
            assertEquals("xx-aurora/transit/aurora:harbour", cached.data.departures.single().stopId)
            assertEquals(seeded.fetchedAtEpochMs, cached.fetchedAtEpochMs)

            val missing =
                KtorScheduleRepository(
                    mockClient(HttpStatusCode.OK, "{"),
                    InMemoryScheduleCache(),
                    clock,
                ).stopDepartures(DEMO_DEPARTURES_QUERY)
            assertTrue(missing.isFailure)
        }

    @Test
    fun `departures fall back to cache when offline`() =
        runTest {
            val cache = InMemoryScheduleCache()
            val seeded =
                KtorScheduleRepository(mockClient(HttpStatusCode.OK, DEPARTURES_JSON), cache, clock)
                    .stopDepartures(DEMO_DEPARTURES_QUERY)
                    .getOrThrow()
            assertEquals(ScheduleDataSource.NETWORK, seeded.source)

            val cached =
                KtorScheduleRepository(
                    mockClient(HttpStatusCode.ServiceUnavailable, "down"),
                    cache,
                    clock,
                ).stopDepartures(DEMO_DEPARTURES_QUERY).getOrThrow()
            assertEquals(ScheduleDataSource.CACHE, cached.source)
            assertEquals("Aurora Harbour", cached.data.stopName)
        }

    @Test
    fun `trip detail falls back to cache when offline`() =
        runTest {
            val cache = InMemoryScheduleCache()
            val seeded =
                KtorScheduleRepository(mockClient(HttpStatusCode.OK, TRIP_JSON), cache, clock)
                    .tripDetailFetch("xx-aurora", "transit", "aurora:bus1:owl:out", "2026-12-19")
                    .getOrThrow()
            assertEquals(ScheduleDataSource.NETWORK, seeded.source)
            assertEquals("aurora:bus1:owl:out", seeded.data.externalId)

            val cached =
                KtorScheduleRepository(
                    mockClient(HttpStatusCode.ServiceUnavailable, "down"),
                    cache,
                    clock,
                ).tripDetailFetch("xx-aurora", "transit", "aurora:bus1:owl:out", "2026-12-19").getOrThrow()
            assertEquals(ScheduleDataSource.CACHE, cached.source)
            assertEquals(seeded.fetchedAtEpochMs, cached.fetchedAtEpochMs)

            val otherPage =
                KtorScheduleRepository(
                    mockClient(HttpStatusCode.ServiceUnavailable, "down"),
                    cache,
                    clock,
                ).tripDetailFetch(
                    "xx-aurora",
                    "transit",
                    "aurora:bus1:owl:out",
                    "2026-12-19",
                    stopOffset = 1,
                )
            assertTrue(otherPage.isFailure)
        }

    @Test
    fun `stop detail falls back to cache when offline`() =
        runTest {
            val cache = InMemoryScheduleCache()
            val seeded =
                KtorScheduleRepository(mockClient(HttpStatusCode.OK, STOP_JSON), cache, clock)
                    .stopDetailFetch("xx-aurora", "transit", "aurora:college-green")
                    .getOrThrow()
            assertEquals(ScheduleDataSource.NETWORK, seeded.source)
            assertEquals("Aurora College Green", seeded.data.name)

            val cached =
                KtorScheduleRepository(
                    mockClient(HttpStatusCode.ServiceUnavailable, "down"),
                    cache,
                    clock,
                ).stopDetailFetch("xx-aurora", "transit", "aurora:college-green").getOrThrow()
            assertEquals(ScheduleDataSource.CACHE, cached.source)
            assertEquals("Aurora College Green", cached.data.name)
            assertEquals(seeded.fetchedAtEpochMs, cached.fetchedAtEpochMs)

            val otherPage =
                KtorScheduleRepository(
                    mockClient(HttpStatusCode.ServiceUnavailable, "down"),
                    cache,
                    clock,
                ).stopDetailFetch("xx-aurora", "transit", "aurora:college-green", routeOffset = 1)
            assertTrue(otherPage.isFailure)
        }

    @Test
    fun `route detail falls back to cache when offline`() =
        runTest {
            val cache = InMemoryScheduleCache()
            val seeded =
                KtorScheduleRepository(mockClient(HttpStatusCode.OK, ROUTE_JSON), cache, clock)
                    .routeDetailFetch("xx-aurora", "transit", "aurora:bus1", "2026-12-19")
                    .getOrThrow()
            assertEquals(ScheduleDataSource.NETWORK, seeded.source)
            assertEquals("B1", seeded.data.shortName)

            val cached =
                KtorScheduleRepository(
                    mockClient(HttpStatusCode.ServiceUnavailable, "down"),
                    cache,
                    clock,
                ).routeDetailFetch("xx-aurora", "transit", "aurora:bus1", "2026-12-19").getOrThrow()
            assertEquals(ScheduleDataSource.CACHE, cached.source)
            assertEquals("B1", cached.data.shortName)
            assertEquals(seeded.fetchedAtEpochMs, cached.fetchedAtEpochMs)

            val otherPage =
                KtorScheduleRepository(
                    mockClient(HttpStatusCode.ServiceUnavailable, "down"),
                    cache,
                    clock,
                ).routeDetailFetch(
                    "xx-aurora",
                    "transit",
                    "aurora:bus1",
                    "2026-12-19",
                    directionOffset = 1,
                )
            assertTrue(otherPage.isFailure)
        }

    @Test
    fun `route timetable falls back to cache when offline`() =
        runTest {
            val cache = InMemoryScheduleCache()
            val seeded =
                KtorScheduleRepository(mockClient(HttpStatusCode.OK, routeTimetablePage(1, startSeconds = 9 * 3600)), cache, clock)
                    .routeDeparturesFetch("xx-aurora.transit", "schedules", "aurora:bus1", "2026-12-19")
                    .getOrThrow()
            assertEquals(ScheduleDataSource.NETWORK, seeded.source)

            val cached =
                KtorScheduleRepository(
                    mockClient(HttpStatusCode.ServiceUnavailable, "down"),
                    cache,
                    clock,
                ).routeDeparturesFetch("xx-aurora.transit", "schedules", "aurora:bus1", "2026-12-19").getOrThrow()
            assertEquals(ScheduleDataSource.CACHE, cached.source)
            assertEquals("Aurora College Green", cached.data.departures.first().stopName)
            assertEquals("xx-aurora", cached.data.providerId)
            assertEquals("transit", cached.data.feedId)
            assertEquals(seeded.fetchedAtEpochMs, cached.fetchedAtEpochMs)
        }

    @Test
    fun `explicit timetable reads the next page when the first page is full`() =
        runTest {
            val seen = mutableListOf<String?>()
            val engine =
                MockEngine { request ->
                    seen += request.url.parameters["offset"]
                    assertEquals("200", request.url.parameters["limit"])
                    val offset = request.url.parameters["offset"]?.toInt() ?: 0
                    val body = if (offset == 0) timetablePage(200, startSeconds = 8 * 3600) else timetablePage(1, startSeconds = 23 * 3600)
                    respond(
                        content = body,
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, "application/json"),
                    )
                }
            val client =
                HttpClient(engine) {
                    install(ContentNegotiation) {
                        json(Json { ignoreUnknownKeys = true })
                    }
                }
            val board =
                KtorScheduleRepository(client, InMemoryScheduleCache(), clock)
                    .stopDepartures(DEMO_DEPARTURES_QUERY)
                    .getOrThrow()
            assertEquals(201, board.data.departures.size)
            assertEquals(listOf(null, "200"), seen)
            assertEquals(200, DeparturesQuery.DEFAULT_LIMIT)
        }


    @Test
    fun `route timetable reads the next page when the first page is full`() =
        runTest {
            val seen = mutableListOf<String?>()
            val engine =
                MockEngine { request ->
                    seen += request.url.parameters["offset"]
                    assertEquals("200", request.url.parameters["limit"])
                    assertEquals("2026-12-19", request.url.parameters["serviceDate"])
                    assertTrue(request.url.encodedPath.endsWith("/departures"))
                    val offset = request.url.parameters["offset"]?.toInt() ?: 0
                    val body = if (offset == 0) routeTimetablePage(200, startSeconds = 9 * 3600) else routeTimetablePage(1, startSeconds = 23 * 3600 + 45 * 60)
                    respond(
                        content = body,
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, "application/json"),
                    )
                }
            val client =
                HttpClient(engine) {
                    install(ContentNegotiation) {
                        json(Json { ignoreUnknownKeys = true })
                    }
                }
            val board =
                KtorScheduleRepository(client, InMemoryScheduleCache(), clock)
                    .routeDepartures("xx-aurora.transit", "schedules", "aurora:bus1", "2026-12-19")
                    .getOrThrow()
            assertEquals(201, board.departures.size)
            assertEquals(listOf(null, "200"), seen)
            assertEquals("Aurora College Green", board.departures.first().stopName)
        }

    @Test
    fun `nearby loader emits content`() =
        runTest {
            val state =
                loadNearbyState(
                    GetNearbyStopsUseCase(repository(HttpStatusCode.OK, NEARBY_JSON)),
                    DEMO_NEARBY_QUERY,
                )
            assertIs<NearbyUiState.Content>(state)
        }

    @Test
    fun `departures loader emits content`() =
        runTest {
            val state =
                loadDeparturesState(
                    GetStopDeparturesUseCase(repository(HttpStatusCode.OK, DEPARTURES_JSON)),
                    DEMO_DEPARTURES_QUERY,
                )
            assertIs<DeparturesUiState.Content>(state)
        }


    @Test
    fun `nearby offline cache is marked stale after soft ttl`() =
        runTest {
            val cache = InMemoryScheduleCache()
            val policy =
                ScheduleCachePolicy(
                    nearbySoftTtlMs = 1_000,
                    nearbyHardTtlMs = 60_000,
                    departuresSoftTtlMs = 1_000,
                    departuresHardTtlMs = 60_000,
                )
            val seedClock = EpochClock { 1_000L }
            KtorScheduleRepository(mockClient(HttpStatusCode.OK, NEARBY_JSON), cache, seedClock, policy)
                .nearbyStops(DEMO_NEARBY_QUERY)
                .getOrThrow()

            val staleClock = EpochClock { 3_000L }
            val cached =
                KtorScheduleRepository(
                    mockClient(HttpStatusCode.BadGateway, "down"),
                    cache,
                    staleClock,
                    policy,
                ).nearbyStops(DEMO_NEARBY_QUERY).getOrThrow()
            assertEquals(ScheduleDataSource.STALE, cached.source)
            assertEquals("Aurora College Green", cached.data.stops.first().name)
        }

    @Test
    fun `departures expired hard ttl does not invent fallback`() =
        runTest {
            val cache = InMemoryScheduleCache()
            val policy =
                ScheduleCachePolicy(
                    nearbySoftTtlMs = 1_000,
                    nearbyHardTtlMs = 2_000,
                    departuresSoftTtlMs = 1_000,
                    departuresHardTtlMs = 2_000,
                )
            KtorScheduleRepository(
                mockClient(HttpStatusCode.OK, DEPARTURES_JSON),
                cache,
                EpochClock { 1_000L },
                policy,
            ).stopDepartures(DEMO_DEPARTURES_QUERY).getOrThrow()

            val result =
                KtorScheduleRepository(
                    mockClient(HttpStatusCode.ServiceUnavailable, "down"),
                    cache,
                    EpochClock { 5_000L },
                    policy,
                ).stopDepartures(DEMO_DEPARTURES_QUERY)
            assertTrue(result.isFailure)
        }

    private fun repository(
        status: HttpStatusCode,
        body: String,
    ): KtorScheduleRepository = KtorScheduleRepository(mockClient(status, body), InMemoryScheduleCache(), clock)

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
        private val DEMO_NEARBY_QUERY =
            NearbyQuery(lat = 53.34440, lon = -6.25970, radiusM = 1500, limit = 50)

        private val DEMO_DEPARTURES_QUERY =
            DeparturesQuery(
                providerId = "xx-aurora",
                feedId = "transit",
                externalId = "aurora:harbour",
                serviceDate = "2026-03-16",
            )

        private val NEARBY_JSON =
            """
            {
              "lat": 53.34440,
              "lon": -6.25970,
              "radiusM": 1500,
              "stops": [
                {
                  "id": "xx-aurora/transit/aurora:college-green",
                  "externalId": "aurora:college-green",
                  "name": "Aurora College Green",
                  "lat": 53.3445,
                  "lon": -6.2598,
                  "distanceM": 12.5,
                  "providerId": "xx-aurora",
                  "feedId": "transit",
                  "stopCode": "SYN-CG",
                  "translatedStopName": "Coláiste Aurora (SYNTHETIC)",
                  "timeZone": "Europe/Dublin",
                  "snapshotId": "aurora-snapshot"
                }
              ]
            }
            """.trimIndent()

        private val SEARCH_JSON =
            """
            {
              "query": "B1",
              "stops": [
                {
                  "id": "xx-aurora/transit/aurora:college-green",
                  "name": "Aurora College Green",
                  "lat": 53.3444,
                  "lon": -6.2597,
                  "providerId": "xx-aurora",
                  "feedId": "transit",
                  "externalId": "aurora:college-green",
                  "platformCode": "CG1",
                  "stopCode": "SYN-CG",
                  "timeZone": "Europe/Dublin",
                  "snapshotId": "aurora-snapshot"
                }
              ],
              "routes": [
                {
                  "id": "xx-aurora/transit/aurora:bus1",
                  "shortName": "B1",
                  "longName": "Harbour Loop",
                  "routeType": 3,
                  "providerId": "xx-aurora",
                  "feedId": "transit",
                  "externalId": "aurora:bus1",
                  "mode": "BUS",
                  "timeZone": "Europe/Dublin",
                  "color": "1F6FEB",
                  "textColor": "FFFFFF",
                  "agencyName": "Aurora Transit (SYNTHETIC DEMO)",
                  "agencyUrl": "https://example.invalid/aurora",
                  "agencyLang": "en",
                  "snapshotId": "aurora-snapshot"
                }
              ]
            }
            """.trimIndent()

        private val SEARCH_TRUNCATED_JSON =
            """
            {
              "query": "Harbour",
              "stopsTruncated": true,
              "routesTruncated": true,
              "stops": [],
              "routes": []
            }
            """.trimIndent()

        private val ROUTE_JSON =
            """
            {
              "id": "xx-aurora/transit/aurora:bus1",
              "externalId": "aurora:bus1",
              "shortName": "B1",
              "longName": "Harbour Loop",
              "description": null,
              "routeType": 3,
              "mode": "BUS",
              "color": "0B6E4F",
              "textColor": "FFFFFF",
              "agencyId": "aurora",
              "agencyName": "Aurora Transit (SYNTHETIC DEMO)",
              "agencyUrl": "https://example.invalid/aurora",
              "agencyLang": "en",
              "providerId": "xx-aurora",
              "feedId": "transit",
              "snapshotId": "11111111-1111-1111-1111-111111111111"
            }
            """.trimIndent()

        private val ROUTE_DIRECTIONS_JSON =
            """
            {
              "id": "xx-aurora/transit/aurora:bus1",
              "externalId": "aurora:bus1",
              "shortName": "B1",
              "longName": "Harbour Loop",
              "description": null,
              "routeType": 3,
              "mode": "BUS",
              "color": "0B6E4F",
              "textColor": "FFFFFF",
              "agencyId": "aurora",
              "agencyName": "Aurora Transit (SYNTHETIC DEMO)",
              "agencyUrl": "https://example.invalid/aurora",
              "providerId": "xx-aurora",
              "feedId": "transit",
              "snapshotId": "11111111-1111-1111-1111-111111111111",
              "serviceDate": "2026-12-18",
              "timeZone": "Europe/Dublin",
              "directions": [
                {
                  "directionId": 0,
                  "headsign": "Harbour via Trinity",
                  "tripShortName": "SYN-WD-OUT",
                  "wheelchairAccessible": 1,
                  "bikesAllowed": 1,
                  "serviceException": 2,
                  "serviceDays": ["monday", "tuesday", "wednesday", "thursday", "friday", "funday"],
                  "serviceStartDate": "2026-01-01",
                  "serviceEndDate": "2026-12-31",
                  "removedServiceDates": ["2026-12-25", "  "],
                  "tripId": "aurora:bus1:wd:out",
                  "shapeId": "aurora:shape:bus1:out",
                  "operatesOnServiceDate": true,
                  "stops": [
                    {
                      "id": "xx-aurora/transit/aurora:college-green",
                      "externalId": "aurora:college-green",
                      "name": "Aurora College Green",
                      "lat": 53.34440,
                      "lon": -6.25970,
                      "stopSequence": 1,
                      "departureTime": "08:00:00",
                      "plannedDepartureAt": "2026-12-18T08:00:00Z",
                      "timeZone": "Europe/Dublin",
                      "freshness": "SCHEDULED",
                      "provenance": "gtfs-schedule",
                      "stopHeadsign": "Harbour via Trinity (SYNTHETIC STOP)",
                      "pickupType": 0,
                      "dropOffType": 1
                    }
                  ],
                  "shape": [
                    { "lat": 53.34440, "lon": -6.25970, "sequence": 1, "shapeDistTraveled": 0.0 },
                    { "lat": 53.34750, "lon": -6.25000, "sequence": 5, "shapeDistTraveled": 900.0 }
                  ]
                }
              ]
            }
            """.trimIndent()

        private val STOP_JSON =
            """
            {
              "id": "xx-aurora/transit/aurora:college-green",
              "externalId": "aurora:college-green",
              "name": "Aurora College Green",
              "stopCode": null,
              "description": null,
              "lat": 53.34440,
              "lon": -6.25970,
              "locationType": 0,
              "parentStation": null,
              "providerId": "xx-aurora",
              "feedId": "transit",
              "timeZone": "Europe/Dublin",
              "snapshotId": "aurora-snapshot",
              "routes": [
                {
                  "id": "xx-aurora/transit/aurora:bus1",
                  "externalId": "aurora:bus1",
                  "providerId": "xx-aurora",
                  "feedId": "transit",
                  "shortName": "B1",
                  "longName": "Harbour Loop",
                  "routeType": 3,
                  "mode": "BUS",
                  "timeZone": "Europe/Dublin",
                  "color": "1F6FEB",
                  "textColor": "FFFFFF",
                  "agencyName": "Aurora Transit (SYNTHETIC DEMO)",
                  "agencyUrl": "https://example.invalid/aurora",
                  "agencyLang": "en"
                }
              ]
            }
            """.trimIndent()

        private val TRIP_JSON =
            """
            {
              "id": "xx-aurora/transit/aurora:bus1:owl:out",
              "externalId": "aurora:bus1:owl:out",
              "routeId": "xx-aurora/transit/aurora:bus1",
              "routeExternalId": "aurora:bus1",
              "routeShortName": "B1",
              "routeLongName": "Harbour Loop",
              "headsign": "Harbour Night Owl (>24:00)",
              "tripShortName": "SYN-OWL",
              "blockId": "SYN-BLOCK-B1",
              "wheelchairAccessible": 1,
              "bikesAllowed": 1,
              "serviceException": 1,
              "serviceDays": ["monday", "tuesday", "wednesday", "thursday", "friday", "saturday"],
              "serviceStartDate": "2026-01-01",
              "serviceEndDate": "2026-12-31",
              "addedServiceDates": ["2026-03-28"],
              "directionId": 0,
              "serviceId": "aurora:overnight",
              "shapeId": "aurora:shape:bus1:out",
              "providerId": "xx-aurora",
              "feedId": "transit",
              "snapshotId": "11111111-1111-1111-1111-111111111111",
              "timeZone": "Europe/Dublin",
              "serviceDate": "2026-12-19",
              "operatesOnServiceDate": true,
              "routeType": 3,
              "mode": "BUS",
              "freshness": "SCHEDULED",
              "color": "1F6FEB",
              "textColor": "FFFFFF",
              "agencyId": "aurora",
              "agencyName": "Aurora Transit (SYNTHETIC DEMO)",
              "agencyUrl": "https://example.invalid/aurora",
              "agencyLang": "en",
              "stopTimes": [
                {
                  "id": "xx-aurora/transit/aurora:college-green",
                  "externalId": "aurora:college-green",
                  "name": "Aurora College Green",
                  "lat": 53.34440,
                  "lon": -6.25970,
                  "stopSequence": 1,
                  "arrivalTime": "23:45:00",
                  "arrivalTimeSeconds": 85500,
                  "departureTime": "23:45:00",
                  "departureTimeSeconds": 85500,
                  "plannedArrivalAt": "2026-12-19T23:45:00Z",
                  "plannedDepartureAt": "2026-12-19T23:45:00Z",
                  "freshness": "SCHEDULED",
                  "provenance": "gtfs-schedule",
                  "timeZone": "Europe/Dublin",
                  "pickupType": 0,
                  "dropOffType": 0
                },
                {
                  "id": "xx-aurora/transit/aurora:harbour",
                  "externalId": "aurora:harbour",
                  "name": "Aurora Harbour Terminal",
                  "lat": 53.34750,
                  "lon": -6.25000,
                  "stopSequence": 4,
                  "arrivalTime": "25:15:00",
                  "arrivalTimeSeconds": 90900,
                  "departureTime": "25:15:00",
                  "departureTimeSeconds": 90900,
                  "plannedArrivalAt": "2026-12-20T01:15:00Z",
                  "plannedDepartureAt": "2026-12-20T01:15:00Z",
                  "pickupType": 1,
                  "dropOffType": 0,
                  "timepoint": 0
                }
              ],
              "shape": [
                { "lat": 53.34440, "lon": -6.25970, "sequence": 1, "shapeDistTraveled": 0.0 },
                { "lat": 53.34750, "lon": -6.25000, "sequence": 5 }
              ]
            }
            """.trimIndent()


        private fun routeTimetablePage(
            count: Int,
            startSeconds: Int,
        ): String {
            val rows =
                (0 until count).joinToString(",") { index ->
                    val seconds = startSeconds + index
                    """
                    {
                      "tripId": "xx-aurora.transit/schedules/aurora:bus1:$index",
                      "routeId": "xx-aurora.transit/schedules/aurora:bus1",
                      "routeShortName": "B1",
                      "headsign": "Harbour",
                      "departureTime": "09:00:00",
                      "departureTimeSeconds": $seconds,
                      "stopSequence": 1,
                      "serviceId": "saturday",
                      "freshness": "SCHEDULED",
                      "stopName": "Aurora College Green"
                    }
                    """.trimIndent()
                }
            return """
                {
                  "routeId": "xx-aurora.transit/schedules/aurora:bus1",
                  "routeShortName": "B1",
                  "serviceDate": "2026-12-19",
                  "timeZone": "Europe/Dublin",
                  "freshness": "SCHEDULED",
                  "providerId": "xx-aurora",
                  "feedId": "transit",
                  "departures": [$rows]
                }
                """.trimIndent()
        }

        private fun timetablePage(
            count: Int,
            startSeconds: Int,
        ): String {
            val rows =
                (0 until count).joinToString(",") { index ->
                    val seconds = startSeconds + index
                    """
                    {
                      "tripId": "xx-aurora/transit/aurora:bus1:$index",
                      "routeId": "xx-aurora/transit/aurora:bus1",
                      "routeShortName": "B1",
                      "headsign": "Harbour",
                      "departureTime": "08:00:00",
                      "departureTimeSeconds": $seconds,
                      "stopSequence": 1,
                      "serviceId": "weekday",
                      "freshness": "SCHEDULED"
                    }
                    """.trimIndent()
                }
            return """
                {
                  "stopId": "xx-aurora/transit/aurora:harbour",
                  "stopName": "Aurora Harbour",
                  "serviceDate": "2026-03-16",
                  "timeZone": "Europe/Dublin",
                  "freshness": "SCHEDULED",
                  "departures": [$rows]
                }
                """.trimIndent()
        }

        private val DEPARTURES_JSON =
            """
            {
              "stopId": "xx-aurora/transit/aurora:harbour",
              "stopName": "Aurora Harbour",
              "serviceDate": "2026-03-16",
              "timeZone": "Europe/Dublin",
              "externalId": "aurora:harbour",
              "snapshotId": "aurora-snapshot",
              "providerId": "xx-aurora",
              "feedId": "transit",
              "freshness": "SCHEDULED",
              "departures": [
                {
                  "tripId": "xx-aurora/transit/aurora:bus1:owl:out",
                  "routeId": "xx-aurora/transit/aurora:bus1",
                  "routeShortName": "B1",
                  "routeLongName": "Harbour Loop",
                  "headsign": "Harbour",
                  "departureTime": "25:15:00",
                  "departureTimeSeconds": 90900,
                  "arrivalTime": "25:15:00",
                  "arrivalTimeSeconds": 90900,
                  "stopSequence": 1,
                  "serviceId": "weekday",
                  "freshness": "SCHEDULED",
                  "agencyName": "Aurora Transit (SYNTHETIC DEMO)",
                  "agencyUrl": "https://example.invalid/aurora",
                  "agencyLang": "en",
                  "serviceDays": ["monday", "tuesday", "wednesday", "thursday", "friday", "saturday"],
                  "serviceStartDate": "2026-01-01",
                  "serviceEndDate": "2026-12-31",
                  "removedServiceDates": ["2026-03-28"],
                  "stopId": "xx-aurora/transit/aurora:harbour",
                  "tripShortName": "SYN-OWL",
                  "blockId": "SYN-BLOCK-B1",
                  "timepoint": 1,
                  "wheelchairAccessible": 1,
                  "bikesAllowed": 1,
                  "directionId": 0,
                  "dropOffType": 1,
                  "stopHeadsign": "Harbour via Trinity (SYNTHETIC STOP)"
                }
              ]
            }
            """.trimIndent()
    }
}
