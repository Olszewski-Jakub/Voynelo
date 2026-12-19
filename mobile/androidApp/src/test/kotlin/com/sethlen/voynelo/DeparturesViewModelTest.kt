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
    }

    @Test
    fun networkBoardDoesNotMarkCacheProvenance() {
        val vm = viewModel(ScheduleDataSource.NETWORK, fetchedAtEpochMs = 1_700_000_000_000L)

        val state = vm.state.value as DeparturesUiState.Content
        assertFalse(state.fromCache) // pragma: allowlist secret
        assertFalse(state.scheduleCacheStale) // pragma: allowlist secret
        assertEquals(1_700_000_000_000L, state.fetchedAtEpochMs)
    }

    private fun viewModel(
        source: ScheduleDataSource,
        fetchedAtEpochMs: Long,
        departures: List<ScheduledDeparture> = listOf(sampleDeparture()),
    ) = DeparturesViewModel(
        getStopDepartures =
            GetStopDeparturesUseCase(
                FakeDeparturesSchedule(source, fetchedAtEpochMs, departures),
            ),
        favouritesRepository = InMemoryFavouritesRepository(),
        stopIdRaw = "xx-aurora.transit/schedules/aurora:college-green",
        stopNameHint = "College Green",
    )

    private fun sampleDeparture() =
        ScheduledDeparture(
            tripId = "xx-aurora.transit/schedules/aurora:bus1:am:out",
            routeId = "xx-aurora.transit/schedules/aurora:bus1",
            routeShortName = "B1",
            headsign = "Harbour",
            departureTime = "16:10:00",
            departureTimeSeconds = 16 * 3600 + 10 * 60,
            stopSequence = 1,
            serviceId = "weekday",
        )
}

private class FakeDeparturesSchedule(
    private val source: ScheduleDataSource,
    private val fetchedAtEpochMs: Long,
    private val departures: List<ScheduledDeparture>,
) : ScheduleRepository {
    override suspend fun nearbyStops(query: NearbyQuery): Result<ScheduleFetch<NearbyStopsResponse>> =
        Result.failure(UnsupportedOperationException())

    override suspend fun search(
        q: String,
        limit: Int,
    ): Result<SearchResponse> = Result.failure(UnsupportedOperationException())

    override suspend fun routeDetail(
        providerId: String,
        feedId: String,
        externalId: String,
    ): Result<RouteDetail> = Result.failure(UnsupportedOperationException())

    override suspend fun tripDetail(
        providerId: String,
        feedId: String,
        externalId: String,
        serviceDate: String?,
    ): Result<TripDetail> = Result.failure(UnsupportedOperationException())

    override suspend fun stopDetail(
        providerId: String,
        feedId: String,
        externalId: String,
    ): Result<StopDetail> = Result.failure(UnsupportedOperationException())

    override suspend fun stopDepartures(query: DeparturesQuery): Result<ScheduleFetch<StopDeparturesResponse>> =
        Result.success(
            ScheduleFetch(
                data =
                    StopDeparturesResponse(
                        stopId = "xx-aurora.transit/schedules/aurora:college-green",
                        stopName = "College Green",
                        serviceDate = "2026-12-19",
                        timeZone = "Europe/Dublin",
                        freshness = "SCHEDULED",
                        departures = departures,
                    ),
                source = source,
                fetchedAtEpochMs = fetchedAtEpochMs,
            ),
        )
}
