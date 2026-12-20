package com.sethlen.voynelo // pragma: allowlist secret

import com.sethlen.voynelo.shared.data.ScheduleRepository // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.DeparturesQuery // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetRouteDetailFetchUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetRouteDeparturesFetchUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.NearbyQuery // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.NearbyStopsResponse // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.RouteDetail // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.RouteDeparturesResponse // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ScheduleDataSource // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ScheduleFetch // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.SearchResponse // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.StopDeparturesResponse // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.StopDetail // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.TripDetail // pragma: allowlist secret
import com.sethlen.voynelo.ui.route.RouteDetailUiState // pragma: allowlist secret
import com.sethlen.voynelo.ui.route.RouteDetailViewModel // pragma: allowlist secret
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RouteDetailViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val routeClock = Clock.fixed(Instant.parse("2026-12-19T23:14:00Z"), ZoneOffset.UTC)

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun openedServiceDateRequestsThatRoutePattern() {
        val repository = FakeRouteSchedule()
        val vm =
            RouteDetailViewModel(
                getRouteDetail = GetRouteDetailFetchUseCase(repository),
                getRouteDepartures = GetRouteDeparturesFetchUseCase(repository),
                routeIdRaw = "xx-aurora.transit/schedules/aurora:bus1",
                initialServiceDate = "2026-12-18",
                clock = routeClock,
            )

        assertEquals("2026-12-18", repository.lastServiceDate)
        assertEquals("2026-12-18", repository.lastTimetableDate)
        assertEquals("2026-12-18", vm.routeDate.value)
    }

    @Test
    fun invalidOpenedServiceDateKeepsTheCurrentRoute() {
        val repository = FakeRouteSchedule()
        val vm =
            RouteDetailViewModel(
                getRouteDetail = GetRouteDetailFetchUseCase(repository),
                getRouteDepartures = GetRouteDeparturesFetchUseCase(repository),
                routeIdRaw = "xx-aurora.transit/schedules/aurora:bus1",
                initialServiceDate = "18/12/2026",
                clock = routeClock,
            )

        assertEquals(null, repository.lastServiceDate)
        assertEquals("", vm.routeDate.value)
    }

    @Test
    fun chosenDateRequestsThatRoutePattern() {
        val repository = FakeRouteSchedule()
        val vm =
            RouteDetailViewModel(
                getRouteDetail = GetRouteDetailFetchUseCase(repository),
                getRouteDepartures = GetRouteDeparturesFetchUseCase(repository),
                routeIdRaw = "xx-aurora.transit/schedules/aurora:bus1",
                clock = routeClock,
            )
        assertEquals(null, repository.lastServiceDate)
        vm.setRouteDate("2026-12-18")
        vm.showRouteDate()

        assertEquals("2026-12-18", repository.lastServiceDate)
        assertEquals("2026-12-18", repository.lastTimetableDate)
        val state = vm.state.value as RouteDetailUiState.Content
        assertEquals("2026-12-18", state.route.serviceDate)
        assertEquals("2026-12-18", state.timetable?.serviceDate)
        assertEquals("09:00:00", state.timetable?.departures?.single()?.departureTime)
    }

    @Test
    fun invalidDateDoesNotReplaceTheCurrentRoute() {
        val repository = FakeRouteSchedule()
        val vm =
            RouteDetailViewModel(
                getRouteDetail = GetRouteDetailFetchUseCase(repository),
                getRouteDepartures = GetRouteDeparturesFetchUseCase(repository),
                routeIdRaw = "xx-aurora.transit/schedules/aurora:bus1",
                clock = routeClock,
            )
        val queriesAfterOpen = repository.queryCount
        vm.setRouteDate("18/12/2026")
        vm.showRouteDate()

        assertEquals(queriesAfterOpen, repository.queryCount)
        assertEquals("Enter a date as YYYY-MM-DD.", vm.dateError.value)
        assertTrue(vm.state.value is RouteDetailUiState.Content)
    }

    @Test
    fun cachedRouteAndTimetableKeepTheFetchTimestamp() {
        val repository = FakeRouteSchedule(cached = true)
        val vm =
            RouteDetailViewModel(
                getRouteDetail = GetRouteDetailFetchUseCase(repository),
                getRouteDepartures = GetRouteDeparturesFetchUseCase(repository),
                routeIdRaw = "xx-aurora.transit/schedules/aurora:bus1",
                clock = routeClock,
            )
        val state = vm.state.value as RouteDetailUiState.Content
        assertTrue(state.routeFromCache)
        assertTrue(state.timetableFromCache)
        assertEquals(1_700_000_000_000L, state.routeFetchedAtEpochMs)
        assertEquals(1_700_000_000_000L, state.timetableFetchedAtEpochMs)
        assertEquals("B1", state.route.shortName)
        assertEquals("23:45:00", state.timetable?.departures?.single()?.departureTime)
        assertEquals("aurora:bus1", state.timetable?.externalId)
        assertEquals("aurora-snapshot", state.timetable?.snapshotId)
        assertEquals("xx-aurora.transit", state.timetable?.providerId)
        assertEquals("schedules", state.timetable?.feedId)
        assertEquals(true, state.timetableRemainingOnly)
    }

    @Test
    fun currentRouteTimetableHidesDeparturesAlreadyPast() {
        val repository = FakeRouteSchedule()
        val vm =
            RouteDetailViewModel(
                getRouteDetail = GetRouteDetailFetchUseCase(repository),
                getRouteDepartures = GetRouteDeparturesFetchUseCase(repository),
                routeIdRaw = "xx-aurora.transit/schedules/aurora:bus1",
                clock = routeClock,
            )
        val state = vm.state.value as RouteDetailUiState.Content
        assertEquals(listOf("23:45:00"), state.timetable?.departures?.map { it.departureTime })
        assertEquals("aurora:bus1", state.timetable?.externalId)
        assertEquals("aurora-snapshot", state.timetable?.snapshotId)
        assertEquals("xx-aurora.transit", state.timetable?.providerId)
        assertEquals("schedules", state.timetable?.feedId)
        assertEquals(true, state.timetableRemainingOnly)
    }
}

private class FakeRouteSchedule(
    private val cached: Boolean = false, // pragma: allowlist secret
) : ScheduleRepository {
    var lastServiceDate: String? = null
    var queryCount: Int = 0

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
    ): Result<RouteDetail> {
        queryCount += 1
        lastServiceDate = serviceDate
        return Result.success(
            RouteDetail(
                id = "xx-aurora.transit/schedules/aurora:bus1",
                externalId = "aurora:bus1",
                shortName = "B1",
                routeType = 3,
                providerId = "xx-aurora",
                feedId = "transit",
                snapshotId = "11111111-1111-1111-1111-111111111111",
                serviceDate = serviceDate ?: "2026-12-19",
            ),
        )
    }

    override suspend fun routeDetailFetch(
        providerId: String,
        feedId: String,
        externalId: String,
        serviceDate: String?,
        directionOffset: Int,
        shapeOffset: Int,
        stopOffset: Int,
    ): Result<ScheduleFetch<RouteDetail>> =
        routeDetail(providerId, feedId, externalId, serviceDate, directionOffset, shapeOffset, stopOffset).map { route ->
            ScheduleFetch(
                route,
                if (cached) ScheduleDataSource.CACHE else ScheduleDataSource.NETWORK,
                if (cached) 1_700_000_000_000L else 0L,
            )
        }

    var lastTimetableDate: String? = null

    override suspend fun routeDepartures(
        providerId: String,
        feedId: String,
        externalId: String,
        serviceDate: String?,
    ): Result<com.sethlen.voynelo.shared.domain.RouteDeparturesResponse> { // pragma: allowlist secret
        lastTimetableDate = serviceDate
        val date = serviceDate ?: "2026-12-19"
        return Result.success(
            com.sethlen.voynelo.shared.domain.RouteDeparturesResponse( // pragma: allowlist secret
                routeId = "xx-aurora.transit/schedules/aurora:bus1",
                routeShortName = "B1",
                serviceDate = date,
                timeZone = "Europe/Dublin",
                freshness = "SCHEDULED",
                externalId = "aurora:bus1",
                snapshotId = "aurora-snapshot",
                providerId = "xx-aurora.transit",
                feedId = "schedules",
                departures =
                    if (date == "2026-12-18") {
                        listOf(
                            com.sethlen.voynelo.shared.domain.ScheduledDeparture( // pragma: allowlist secret
                                tripId = "xx-aurora.transit/schedules/aurora:bus1:wd:out",
                                routeId = "xx-aurora.transit/schedules/aurora:bus1",
                                routeShortName = "B1",
                                headsign = "Harbour",
                                departureTime = "09:00:00",
                                departureTimeSeconds = 9 * 3600,
                                stopSequence = 1,
                                serviceId = "weekday",
                                serviceDate = date,
                                stopName = "Aurora College Green",
                            ),
                        )
                    } else {
                        listOf(
                            com.sethlen.voynelo.shared.domain.ScheduledDeparture( // pragma: allowlist secret
                                tripId = "xx-aurora.transit/schedules/aurora:bus1:sa:out",
                                routeId = "xx-aurora.transit/schedules/aurora:bus1",
                                routeShortName = "B1",
                                headsign = "Harbour",
                                departureTime = "09:00:00",
                                departureTimeSeconds = 9 * 3600,
                                stopSequence = 1,
                                serviceId = "saturday",
                                serviceDate = date,
                                stopName = "Aurora College Green",
                            ),
                            com.sethlen.voynelo.shared.domain.ScheduledDeparture( // pragma: allowlist secret
                                tripId = "xx-aurora.transit/schedules/aurora:bus1:owl:out",
                                routeId = "xx-aurora.transit/schedules/aurora:bus1",
                                routeShortName = "B1",
                                headsign = "Harbour",
                                departureTime = "23:45:00",
                                departureTimeSeconds = 23 * 3600 + 45 * 60,
                                stopSequence = 1,
                                serviceId = "overnight",
                                serviceDate = date,
                                stopName = "Aurora College Green",
                            ),
                        )
                    },
            ),
        )
    }

    override suspend fun routeDeparturesFetch(
        providerId: String,
        feedId: String,
        externalId: String,
        serviceDate: String?,
    ): Result<ScheduleFetch<RouteDeparturesResponse>> =
        routeDepartures(providerId, feedId, externalId, serviceDate).map { board ->
            ScheduleFetch(
                board,
                if (cached) ScheduleDataSource.CACHE else ScheduleDataSource.NETWORK,
                if (cached) 1_700_000_000_000L else 0L,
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

    override suspend fun stopDetail(
        providerId: String,
        feedId: String,
        externalId: String,
        routeOffset: Int,
    ): Result<StopDetail> = Result.failure(UnsupportedOperationException())

    override suspend fun stopDepartures(query: DeparturesQuery): Result<ScheduleFetch<StopDeparturesResponse>> =
        Result.failure(UnsupportedOperationException())
}
