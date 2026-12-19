package com.sethlen.voynelo // pragma: allowlist secret

import com.sethlen.voynelo.shared.data.ScheduleRepository // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.DeparturesQuery // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetStopDeparturesUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetRouteDeparturesFetchUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ScheduledDeparture // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.SearchStopHit // pragma: allowlist secret
import com.sethlen.voynelo.ui.search.SearchStopNext // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.NearbyQuery // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.RouteDeparturesResponse // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.NearbyStopsResponse // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.RouteDetail // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ScheduleDataSource // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ScheduleFetch // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.SearchResponse // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.SearchRouteHit // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.SearchScheduleFetchUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.StopDeparturesResponse // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.StopDetail // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.TripDetail // pragma: allowlist secret
import com.sethlen.voynelo.ui.search.SearchUiState // pragma: allowlist secret
import com.sethlen.voynelo.ui.search.SearchViewModel // pragma: allowlist secret
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val searchClock = Clock.fixed(Instant.parse("2026-12-19T23:14:00Z"), ZoneOffset.UTC)

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun cachedSearchKeepsTheFetchTimestamp() =
        runTest {
            val vm = SearchViewModel(
                SearchScheduleFetchUseCase(FakeSearchSchedule(cached = true)),
                GetStopDeparturesUseCase(FakeSearchSchedule(cached = true)),
                GetRouteDeparturesFetchUseCase(FakeSearchSchedule(cached = true)),
                searchClock,
            )
            vm.onQueryChange("B1")
            advanceTimeBy(250)
            runCurrent()
            val state = vm.state.value as SearchUiState.Content
        assertTrue(state.fromCache)
        assertEquals(1_700_000_000_000L, state.fetchedAtEpochMs)
            assertEquals("B1", state.result.routes.first().shortName)
        }

    @Test
    fun searchStopShowsThePublishedNextDeparture() =
        runTest {
            val repo = FakeSearchSchedule(includeStop = true)
            val vm = SearchViewModel(SearchScheduleFetchUseCase(repo), GetStopDeparturesUseCase(repo), GetRouteDeparturesFetchUseCase(repo), searchClock)
            vm.onQueryChange("College")
            advanceTimeBy(250)
            runCurrent()
            val state = vm.state.value as SearchUiState.Content
            val next = state.nextDepartures["xx-aurora.transit/schedules/aurora:college-green"] as SearchStopNext.Ready
            assertEquals("23:45:00", next.next?.departureTime)
            assertEquals("SCHEDULED", next.next?.freshness)
            assertEquals("2026-12-19T23:45:00Z", next.next?.plannedDepartureAt)
        }

    @Test
    fun failedSearchDepartureStaysUnavailable() =
        runTest {
            val repo = FakeSearchSchedule(includeStop = true, failDepartures = true)
            val vm = SearchViewModel(SearchScheduleFetchUseCase(repo), GetStopDeparturesUseCase(repo), GetRouteDeparturesFetchUseCase(repo), searchClock)
            vm.onQueryChange("College")
            advanceTimeBy(250)
            runCurrent()
            val state = vm.state.value as SearchUiState.Content
            assertTrue(state.nextDepartures["xx-aurora.transit/schedules/aurora:college-green"] is SearchStopNext.Unavailable)
        }

    @Test
    fun searchRouteShowsTheRemainingNextDeparture() =
        runTest {
            val repo = FakeSearchSchedule(includeRouteBoard = true)
            val vm = SearchViewModel(SearchScheduleFetchUseCase(repo), GetStopDeparturesUseCase(repo), GetRouteDeparturesFetchUseCase(repo), searchClock)
            vm.onQueryChange("B1")
            advanceTimeBy(250)
            runCurrent()
            val state = vm.state.value as SearchUiState.Content
            val next = state.nextRouteDepartures["xx-aurora.transit/schedules/aurora:bus1"] as SearchStopNext.Ready
            assertEquals("23:45:00", next.next?.departureTime)
            assertEquals("SCHEDULED", next.next?.freshness)
            assertEquals("Aurora College Green", next.next?.stopName)
        }

    @Test
    fun failedSearchRouteDepartureStaysUnavailable() =
        runTest {
            val repo = FakeSearchSchedule(failRouteDepartures = true)
            val vm = SearchViewModel(SearchScheduleFetchUseCase(repo), GetStopDeparturesUseCase(repo), GetRouteDeparturesFetchUseCase(repo), searchClock)
            vm.onQueryChange("B1")
            advanceTimeBy(250)
            runCurrent()
            val state = vm.state.value as SearchUiState.Content
            assertTrue(state.nextRouteDepartures["xx-aurora.transit/schedules/aurora:bus1"] is SearchStopNext.Unavailable)
        }
}

private class FakeSearchSchedule(
    private val cached: Boolean = false, // pragma: allowlist secret
    private val includeStop: Boolean = false, // pragma: allowlist secret
    private val failDepartures: Boolean = false, // pragma: allowlist secret
    private val includeRouteBoard: Boolean = false, // pragma: allowlist secret
    private val failRouteDepartures: Boolean = false, // pragma: allowlist secret
) : ScheduleRepository {
    override suspend fun nearbyStops(query: NearbyQuery): Result<ScheduleFetch<NearbyStopsResponse>> =
        Result.failure(UnsupportedOperationException())

    override suspend fun search(
        q: String,
        limit: Int,
        stopOffset: Int,
        routeOffset: Int,
    ): Result<SearchResponse> = searchFetch(q, limit, stopOffset, routeOffset).map { it.data }

    override suspend fun searchFetch(
        q: String,
        limit: Int,
        stopOffset: Int,
        routeOffset: Int,
    ): Result<ScheduleFetch<SearchResponse>> =
        Result.success(
            ScheduleFetch(
                data =
                    SearchResponse(
                        query = q,
                        stops =
                            if (includeStop) {
                                listOf(
                                    SearchStopHit(
                                        id = "xx-aurora.transit/schedules/aurora:college-green",
                                        name = "Aurora College Green",
                                        providerId = "xx-aurora.transit",
                                        feedId = "schedules",
                                    ),
                                )
                            } else {
                                emptyList()
                            },
                        routes =
                            listOf(
                                SearchRouteHit(
                                    id = "xx-aurora.transit/schedules/aurora:bus1",
                                    shortName = "B1",
                                    longName = "Harbour Loop",
                                    routeType = 3,
                                    providerId = "xx-aurora.transit",
                                    feedId = "schedules",
                                    mode = "BUS",
                                ),
                            ),
                    ),
                source = if (cached) ScheduleDataSource.CACHE else ScheduleDataSource.NETWORK,
                fetchedAtEpochMs = if (cached) 1_700_000_000_000L else 0L,
            ),
        )

    override suspend fun routeDetail(
        providerId: String,
        feedId: String,
        externalId: String,
        serviceDate: String?,
        directionOffset: Int,
        shapeOffset: Int,
        stopOffset: Int,
    ): Result<RouteDetail> = Result.failure(UnsupportedOperationException())

    override suspend fun routeDepartures(
        providerId: String,
        feedId: String,
        externalId: String,
        serviceDate: String?,
    ): Result<RouteDeparturesResponse> {
        if (failRouteDepartures || !includeRouteBoard) return Result.failure(UnsupportedOperationException())
        return Result.success(
            RouteDeparturesResponse(
                routeId = "xx-aurora.transit/schedules/aurora:bus1",
                routeShortName = "B1",
                routeLongName = "Harbour Loop",
                serviceDate = "2026-12-19",
                timeZone = "Europe/Dublin",
                freshness = "SCHEDULED",
                departures =
                    listOf(
                        ScheduledDeparture(
                            tripId = "xx-aurora.transit/schedules/aurora:bus1:sa:out",
                            routeId = "xx-aurora.transit/schedules/aurora:bus1",
                            routeShortName = "B1",
                            headsign = "Harbour via Trinity",
                            departureTime = "09:00:00",
                            departureTimeSeconds = 9 * 3600,
                            stopSequence = 1,
                            serviceId = "aurora:saturday",
                            freshness = "CANCELLED",
                            plannedDepartureAt = "2026-12-19T09:00:00Z",
                            serviceDate = "2026-12-19",
                            stopId = "xx-aurora.transit/schedules/aurora:college-green",
                            stopName = "Aurora College Green",
                        ),
                        ScheduledDeparture(
                            tripId = "xx-aurora.transit/schedules/aurora:bus1:owl:out",
                            routeId = "xx-aurora.transit/schedules/aurora:bus1",
                            routeShortName = "B1",
                            headsign = "Harbour",
                            departureTime = "23:45:00",
                            departureTimeSeconds = 23 * 3600 + 45 * 60,
                            stopSequence = 1,
                            serviceId = "aurora:overnight",
                            freshness = "SCHEDULED",
                            plannedDepartureAt = "2026-12-19T23:45:00Z",
                            serviceDate = "2026-12-19",
                            stopId = "xx-aurora.transit/schedules/aurora:college-green",
                            stopName = "Aurora College Green",
                        ),
                    ),
            ),
        )
    }

    override suspend fun tripDetail(
        providerId: String,
        feedId: String,
        externalId: String,
        serviceDate: String?,
        stopOffset: Int,
        shapeOffset: Int,
    ): Result<TripDetail> = Result.failure(UnsupportedOperationException())

    override suspend fun stopDepartures(query: DeparturesQuery): Result<ScheduleFetch<StopDeparturesResponse>> {
        if (failDepartures || !includeStop) return Result.failure(UnsupportedOperationException())
        return Result.success(
            ScheduleFetch(
                data =
                    StopDeparturesResponse(
                        stopId = "xx-aurora.transit/schedules/aurora:college-green",
                        stopName = "Aurora College Green",
                        serviceDate = "2026-12-19",
                        timeZone = "Europe/Dublin",
                        freshness = "SCHEDULED",
                        departures =
                            listOf(
                                ScheduledDeparture(
                                    tripId = "xx-aurora.transit/schedules/aurora:bus1:owl:out",
                                    routeId = "xx-aurora.transit/schedules/aurora:bus1",
                                    routeShortName = "B1",
                                    headsign = "Harbour",
                                    departureTime = "23:45:00",
                                    departureTimeSeconds = 23 * 3600 + 45 * 60,
                                    stopSequence = 1,
                                    serviceId = "aurora:overnight",
                                    freshness = "SCHEDULED",
                                    plannedDepartureAt = "2026-12-19T23:45:00Z",
                                ),
                            ),
                    ),
                source = ScheduleDataSource.NETWORK,
                fetchedAtEpochMs = 0L,
            ),
        )
    }

    override suspend fun stopDetail(
        providerId: String,
        feedId: String,
        externalId: String,
        routeOffset: Int,
    ): Result<StopDetail> = Result.failure(UnsupportedOperationException())
}
