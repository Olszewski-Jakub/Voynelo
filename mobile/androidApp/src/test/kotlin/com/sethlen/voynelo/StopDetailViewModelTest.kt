package com.sethlen.voynelo // pragma: allowlist secret

import com.sethlen.voynelo.shared.data.ScheduleRepository // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.local.InMemoryFavouritesRepository // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.DeparturesQuery // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetStopDeparturesUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetStopDetailFetchUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.NearbyQuery // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.NearbyStopsResponse // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.RouteDeparturesResponse // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.RouteDetail // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ScheduleDataSource // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ScheduleFetch // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ScheduledDeparture // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.SearchResponse // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.StopDeparturesResponse // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.StopDetail // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.TripDetail // pragma: allowlist secret
import com.sethlen.voynelo.ui.search.SearchStopNext // pragma: allowlist secret
import com.sethlen.voynelo.ui.stop.StopDetailUiState // pragma: allowlist secret
import com.sethlen.voynelo.ui.stop.StopDetailViewModel // pragma: allowlist secret
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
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
class StopDetailViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val stopClock = Clock.fixed(Instant.parse("2026-12-19T23:14:00Z"), ZoneOffset.UTC)

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun stopDetailShowsThePublishedNextDeparture() =
        runTest {
            val repo = FakeStopDetailSchedule()
            val vm =
                StopDetailViewModel(
                    getStopDetail = GetStopDetailFetchUseCase(repo),
                    favouritesRepository = InMemoryFavouritesRepository(),
                    stopIdRaw = "xx-aurora.transit/schedules/aurora:college-green",
                    getStopDepartures = GetStopDeparturesUseCase(repo),
                    clock = stopClock,
                )
            runCurrent()
            val state = vm.state.value as StopDetailUiState.Content
            val next = state.nextDeparture as SearchStopNext.Ready
            assertEquals("23:45:00", next.next?.departureTime)
            assertEquals("SCHEDULED", next.next?.freshness)
        }

    @Test
    fun failedStopDepartureStaysUnavailable() =
        runTest {
            val repo = FakeStopDetailSchedule(failDepartures = true)
            val vm =
                StopDetailViewModel(
                    getStopDetail = GetStopDetailFetchUseCase(repo),
                    favouritesRepository = InMemoryFavouritesRepository(),
                    stopIdRaw = "xx-aurora.transit/schedules/aurora:college-green",
                    getStopDepartures = GetStopDeparturesUseCase(repo),
                    clock = stopClock,
                )
            runCurrent()
            val state = vm.state.value as StopDetailUiState.Content
            assertTrue(state.nextDeparture is SearchStopNext.Unavailable)
        }

    @Test
    fun stopDetailUsesTheOpenedServiceDate() =
        runTest {
            val repo = FakeStopDetailSchedule()
            val vm =
                StopDetailViewModel(
                    getStopDetail = GetStopDetailFetchUseCase(repo),
                    favouritesRepository = InMemoryFavouritesRepository(),
                    stopIdRaw = "xx-aurora.transit/schedules/aurora:college-green",
                    getStopDepartures = GetStopDeparturesUseCase(repo),
                    initialServiceDate = "2026-12-18",
                    clock = stopClock,
                )
            runCurrent()
            val state = vm.state.value as StopDetailUiState.Content
            val next = state.nextDeparture as SearchStopNext.Ready
            assertEquals("2026-12-18", repo.lastServiceDate)
            assertEquals("2026-12-18", state.departureServiceDate)
            assertEquals("08:03:00", next.next?.departureTime)
            assertEquals("LIVE_OPERATOR", next.next?.freshness)
        }

    @Test
    fun invalidOpenedServiceDateKeepsTheCurrentBoard() =
        runTest {
            val repo = FakeStopDetailSchedule()
            val vm =
                StopDetailViewModel(
                    getStopDetail = GetStopDetailFetchUseCase(repo),
                    favouritesRepository = InMemoryFavouritesRepository(),
                    stopIdRaw = "xx-aurora.transit/schedules/aurora:college-green",
                    getStopDepartures = GetStopDeparturesUseCase(repo),
                    initialServiceDate = "not-a-date",
                    clock = stopClock,
                )
            runCurrent()
            val state = vm.state.value as StopDetailUiState.Content
            val next = state.nextDeparture as SearchStopNext.Ready
            assertEquals(null, repo.lastServiceDate)
            assertEquals(null, state.departureServiceDate)
            assertEquals("23:45:00", next.next?.departureTime)
        }

    @Test
    fun stopDetailOpenedTodayShowsTheRemainingDeparture() =
        runTest {
            val repo = FakeStopDetailSchedule()
            val vm =
                StopDetailViewModel(
                    getStopDetail = GetStopDetailFetchUseCase(repo),
                    favouritesRepository = InMemoryFavouritesRepository(),
                    stopIdRaw = "xx-aurora.transit/schedules/aurora:college-green",
                    getStopDepartures = GetStopDeparturesUseCase(repo),
                    initialServiceDate = "2026-12-19",
                    clock = stopClock,
                )
            runCurrent()
            val state = vm.state.value as StopDetailUiState.Content
            val next = state.nextDeparture as SearchStopNext.Ready
            assertEquals("2026-12-19", repo.lastServiceDate)
            assertEquals(null, state.departureServiceDate)
            assertEquals("23:45:00", next.next?.departureTime)
            assertEquals("SCHEDULED", next.next?.freshness)
            assertEquals(
                "xx-aurora.transit/schedules/aurora:bus1",
                state.boardDepartures.firstOrNull { it.routeId == "xx-aurora.transit/schedules/aurora:bus1" }?.routeId,
            )
            assertEquals("23:45:00", state.boardDepartures.first { it.routeId.endsWith("aurora:bus1") }.departureTime)
            assertEquals(null, state.boardDepartures.firstOrNull { it.routeId.endsWith("aurora:tram1") })
            assertEquals(true, state.boardComplete)
        }
}

private class FakeStopDetailSchedule(
    private val failDepartures: Boolean = false, // pragma: allowlist secret
) : ScheduleRepository {
    var lastServiceDate: String? = null

    override suspend fun nearbyStops(query: NearbyQuery): Result<ScheduleFetch<NearbyStopsResponse>> =
        Result.failure(UnsupportedOperationException())

    override suspend fun search(
        q: String,
        limit: Int,
        stopOffset: Int,
        routeOffset: Int,
    ): Result<SearchResponse> = Result.failure(UnsupportedOperationException())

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
    ): Result<RouteDeparturesResponse> = Result.failure(UnsupportedOperationException())

    override suspend fun tripDetail(
        providerId: String,
        feedId: String,
        externalId: String,
        serviceDate: String?,
        stopOffset: Int,
        shapeOffset: Int,
    ): Result<TripDetail> = Result.failure(UnsupportedOperationException())

    override suspend fun stopDepartures(query: DeparturesQuery): Result<ScheduleFetch<StopDeparturesResponse>> {
        lastServiceDate = query.serviceDate
        if (failDepartures) return Result.failure(UnsupportedOperationException())
        return Result.success(
            ScheduleFetch(
                data =
                    StopDeparturesResponse(
                        stopId = "xx-aurora.transit/schedules/aurora:college-green",
                        stopName = "Aurora College Green",
                        serviceDate = query.serviceDate ?: "2026-12-19",
                        timeZone = "Europe/Dublin",
                        freshness = "SCHEDULED",
                        departures =
                            if (query.serviceDate == "2026-12-19") {
                                listOf(
                                    ScheduledDeparture(
                                        tripId = "xx-aurora.transit/schedules/aurora:bus1:sa:out",
                                        routeId = "xx-aurora.transit/schedules/aurora:bus1",
                                        routeShortName = "B1",
                                        headsign = "Harbour",
                                        departureTime = "09:00:00",
                                        departureTimeSeconds = 9 * 3600,
                                        stopSequence = 1,
                                        serviceId = "aurora:saturday",
                                        freshness = "CANCELLED",
                                        plannedDepartureAt = "2026-12-19T09:00:00Z",
                                        serviceDate = "2026-12-19",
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
                                    ),
                                )
                            } else if (query.serviceDate == "2026-12-18") {
                                listOf(
                                    ScheduledDeparture(
                                        tripId = "xx-aurora.transit/schedules/aurora:bus1:wd:out",
                                        routeId = "xx-aurora.transit/schedules/aurora:bus1",
                                        routeShortName = "B1",
                                        headsign = "Harbour",
                                        departureTime = "08:03:00",
                                        departureTimeSeconds = 8 * 3600 + 3 * 60,
                                        stopSequence = 1,
                                        serviceId = "aurora:weekday",
                                        freshness = "LIVE_OPERATOR",
                                        plannedDepartureAt = "2026-12-18T08:00:00Z",
                                        estimatedDepartureAt = "2026-12-18T08:03:00Z",
                                    ),
                                )
                            } else {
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
                                )
                            },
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
    ): Result<StopDetail> =
        Result.success(
            StopDetail(
                id = "xx-aurora.transit/schedules/aurora:college-green",
                externalId = "aurora:college-green",
                name = "Aurora College Green",
                providerId = providerId,
                feedId = feedId,
                lat = 53.3444,
                lon = -6.2597,
            ),
        )
}
