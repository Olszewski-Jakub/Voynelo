package com.sethlen.voynelo // pragma: allowlist secret

import com.sethlen.voynelo.shared.data.ScheduleRepository // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.local.InMemoryFavouritesRepository // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.DeparturesQuery // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetStopDeparturesUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.NearbyQuery // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.NearbyStopsResponse // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.RouteDetail // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ScheduleDataSource // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ScheduleFetch // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ScheduledDeparture // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.SearchResponse // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.StopDeparturesResponse // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.StopDetail // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.TripDetail // pragma: allowlist secret
import com.sethlen.voynelo.ui.departures.DeparturesUiState // pragma: allowlist secret
import com.sethlen.voynelo.ui.departures.DeparturesViewModel // pragma: allowlist secret
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse // pragma: allowlist secret
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class DeparturesViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun cacheBoardKeepsFetchedAtTimestamp() {
        val vm = viewModel(ScheduleDataSource.CACHE, fetchedAtEpochMs = 1_700_000_000_000L)

        val state = vm.state.value as DeparturesUiState.Content
        assertTrue(state.fromCache)
        assertFalse(state.scheduleCacheStale) // pragma: allowlist secret
        assertEquals(1_700_000_000_000L, state.fetchedAtEpochMs)
        assertEquals("Europe/Dublin", state.timeZone)
    }

    @Test
    fun staleCacheBoardKeepsFetchedAtTimestamp() {
        val vm = viewModel(ScheduleDataSource.STALE, fetchedAtEpochMs = 1_700_000_000_000L)

        val state = vm.state.value as DeparturesUiState.Content
        assertFalse(state.fromCache) // pragma: allowlist secret
        assertTrue(state.scheduleCacheStale)
        assertEquals(1_700_000_000_000L, state.fetchedAtEpochMs)
    }

    @Test
    fun emptyCacheBoardStillExposesFetchedAtTimestamp() {
        val vm =
            viewModel(
                source = ScheduleDataSource.CACHE,
                fetchedAtEpochMs = 0L,
                departures = emptyList(),
            )

        val state = vm.state.value as DeparturesUiState.Empty
        assertTrue(state.fromCache)
        assertEquals(0L, state.fetchedAtEpochMs)
        assertEquals("CG1", state.platformCode)
        assertEquals("xx-aurora.transit/schedules/aurora:college-green", state.stopId)
        assertEquals("aurora:college-green", state.externalId)
        assertEquals("aurora-snapshot", state.snapshotId)
        assertEquals("xx-aurora.transit", state.providerId)
        assertEquals("schedules", state.feedId)
    }

    @Test
    fun networkBoardDoesNotMarkCacheProvenance() {
        val vm = viewModel(ScheduleDataSource.NETWORK, fetchedAtEpochMs = 1_700_000_000_000L)

        val state = vm.state.value as DeparturesUiState.Content
        assertFalse(state.fromCache) // pragma: allowlist secret
        assertFalse(state.scheduleCacheStale) // pragma: allowlist secret
        assertEquals(1_700_000_000_000L, state.fetchedAtEpochMs)
        assertEquals("CG1", state.platformCode)
        assertEquals("xx-aurora.transit/schedules/aurora:college-green", state.stopId)
        assertEquals("aurora:college-green", state.externalId)
        assertEquals("aurora-snapshot", state.snapshotId)
        assertEquals("xx-aurora.transit", state.providerId)
        assertEquals("schedules", state.feedId)
    }

    @Test
    fun currentBoardHidesDeparturesAlreadyPast() {
        val vm =
            viewModel(
                source = ScheduleDataSource.NETWORK,
                fetchedAtEpochMs = 1_700_000_000_000L,
                departures =
                    listOf(
                        sampleDeparture(
                            tripId = "xx-aurora.transit/schedules/aurora:bus1:sa:out",
                            departureTime = "09:06:00",
                            departureTimeSeconds = 9 * 3600 + 6 * 60,
                            freshness = "CANCELLED",
                        ),
                        sampleDeparture(
                            tripId = "xx-aurora.transit/schedules/aurora:bus1:owl:out",
                            departureTime = "24:05:00",
                            departureTimeSeconds = 24 * 3600 + 5 * 60,
                        ),
                    ),
                clock = Clock.fixed(Instant.parse("2026-12-19T13:50:00Z"), ZoneOffset.UTC),
            )

        val state = vm.state.value as DeparturesUiState.Content
        assertEquals(listOf("24:05:00"), state.departures.map { it.departureTime })
        assertEquals("SCHEDULED", state.freshness.name)
    }

    @Test
    fun openedServiceDateRequestsThatTimetable() {
        val schedule =
            FakeDeparturesSchedule(
                ScheduleDataSource.NETWORK,
                fetchedAtEpochMs = 1_700_000_000_000L,
                departures =
                    listOf(
                        sampleDeparture(
                            tripId = "xx-aurora.transit/schedules/aurora:bus1:sa:out",
                            departureTime = "09:06:00",
                            departureTimeSeconds = 9 * 3600 + 6 * 60,
                            freshness = "CANCELLED",
                        ),
                    ),
            )
        val vm =
            DeparturesViewModel(
                getStopDepartures = GetStopDeparturesUseCase(schedule),
                favouritesRepository = InMemoryFavouritesRepository(),
                stopIdRaw = "xx-aurora.transit/schedules/aurora:college-green",
                stopNameHint = "College Green",
                initialServiceDate = "2026-12-18",
                clock = Clock.fixed(Instant.parse("2026-12-19T13:50:00Z"), ZoneOffset.UTC),
            )

        assertEquals("2026-12-18", schedule.lastServiceDate)
        assertEquals("2026-12-18", vm.boardDate.value)
    }

    @Test
    fun invalidOpenedServiceDateKeepsTheCurrentBoard() {
        val schedule =
            FakeDeparturesSchedule(
                ScheduleDataSource.NETWORK,
                fetchedAtEpochMs = 1_700_000_000_000L,
                departures = listOf(sampleDeparture()),
            )
        DeparturesViewModel(
            getStopDepartures = GetStopDeparturesUseCase(schedule),
            favouritesRepository = InMemoryFavouritesRepository(),
            stopIdRaw = "xx-aurora.transit/schedules/aurora:college-green",
            stopNameHint = "College Green",
            initialServiceDate = "18/12/2026",
            clock = Clock.fixed(Instant.parse("2026-12-19T12:00:00Z"), ZoneOffset.UTC),
        )

        assertEquals(null, schedule.lastServiceDate)
    }

    @Test
    fun chosenDateRequestsThatTimetableAndKeepsEarlierRows() {
        val schedule =
            FakeDeparturesSchedule(
                ScheduleDataSource.NETWORK,
                fetchedAtEpochMs = 1_700_000_000_000L,
                departures =
                    listOf(
                        sampleDeparture(
                            tripId = "xx-aurora.transit/schedules/aurora:bus1:sa:out",
                            departureTime = "09:06:00",
                            departureTimeSeconds = 9 * 3600 + 6 * 60,
                            freshness = "CANCELLED",
                        ),
                    ),
            )
        val vm =
            DeparturesViewModel(
                getStopDepartures = GetStopDeparturesUseCase(schedule),
                favouritesRepository = InMemoryFavouritesRepository(),
                stopIdRaw = "xx-aurora.transit/schedules/aurora:college-green",
                stopNameHint = "College Green",
                clock = Clock.fixed(Instant.parse("2026-12-19T13:50:00Z"), ZoneOffset.UTC),
            )
        vm.setBoardDate("2026-12-20")
        vm.showBoardDate()

        assertEquals("2026-12-20", schedule.lastServiceDate)
        val state = vm.state.value as DeparturesUiState.Content
        assertEquals("2026-12-20", state.serviceDate)
        assertEquals(listOf("09:06:00"), state.departures.map { it.departureTime })
    }

    @Test
    fun invalidDateDoesNotReplaceTheCurrentBoard() {
        val schedule =
            FakeDeparturesSchedule(
                ScheduleDataSource.NETWORK,
                fetchedAtEpochMs = 1_700_000_000_000L,
                departures = listOf(sampleDeparture()),
            )
        val vm =
            DeparturesViewModel(
                getStopDepartures = GetStopDeparturesUseCase(schedule),
                favouritesRepository = InMemoryFavouritesRepository(),
                stopIdRaw = "xx-aurora.transit/schedules/aurora:college-green",
                stopNameHint = "College Green",
                clock = Clock.fixed(Instant.parse("2026-12-19T12:00:00Z"), ZoneOffset.UTC),
            )
        val queriesAfterOpen = schedule.queryCount
        vm.setBoardDate("19/12/2026")
        vm.showBoardDate()

        assertEquals(queriesAfterOpen, schedule.queryCount)
        assertEquals("Enter a date as YYYY-MM-DD.", vm.dateError.value)
        assertTrue(vm.state.value is DeparturesUiState.Content)
    }

    private fun viewModel(
        source: ScheduleDataSource,
        fetchedAtEpochMs: Long,
        departures: List<ScheduledDeparture> = listOf(sampleDeparture()),
        clock: Clock = Clock.fixed(Instant.parse("2026-12-19T12:00:00Z"), ZoneOffset.UTC),
    ) = DeparturesViewModel(
        getStopDepartures =
            GetStopDeparturesUseCase(
                FakeDeparturesSchedule(source, fetchedAtEpochMs, departures),
            ),
        favouritesRepository = InMemoryFavouritesRepository(),
        stopIdRaw = "xx-aurora.transit/schedules/aurora:college-green",
        stopNameHint = "College Green",
        clock = clock,
    )

    private fun sampleDeparture(
        tripId: String = "xx-aurora.transit/schedules/aurora:bus1:am:out",
        departureTime: String = "16:10:00",
        departureTimeSeconds: Int = 16 * 3600 + 10 * 60,
        freshness: String = "SCHEDULED",
    ) = ScheduledDeparture(
        tripId = tripId,
        routeId = "xx-aurora.transit/schedules/aurora:bus1",
        routeShortName = "B1",
        headsign = "Harbour",
        departureTime = departureTime,
        departureTimeSeconds = departureTimeSeconds,
        stopSequence = 1,
        serviceId = "weekday",
        freshness = freshness,
    )
}

private class FakeDeparturesSchedule(
    private val source: ScheduleDataSource,
    private val fetchedAtEpochMs: Long,
    private val departures: List<ScheduledDeparture>,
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
    ): Result<RouteDetail> = Result.failure(UnsupportedOperationException())


    override suspend fun routeDepartures(
        providerId: String,
        feedId: String,
        externalId: String,
        serviceDate: String?,
    ): Result<com.sethlen.voynelo.shared.domain.RouteDeparturesResponse> = // pragma: allowlist secret
        Result.failure(UnsupportedOperationException())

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

    override suspend fun stopDepartures(query: DeparturesQuery): Result<ScheduleFetch<StopDeparturesResponse>> {
        queryCount += 1
        lastServiceDate = query.serviceDate
        return Result.success(
            ScheduleFetch(
                data =
                    StopDeparturesResponse(
                        stopId = "xx-aurora.transit/schedules/aurora:college-green",
                        stopName = "College Green",
                        serviceDate = query.serviceDate ?: "2026-12-19",
                        timeZone = "Europe/Dublin",
                        freshness = "SCHEDULED",
                        departures = departures,
                        platformCode = "CG1",
                        externalId = "aurora:college-green",
                        snapshotId = "aurora-snapshot",
                        providerId = "xx-aurora.transit",
                        feedId = "schedules",
                    ),
                source = source,
                fetchedAtEpochMs = fetchedAtEpochMs,
            ),
        )
    }
}
