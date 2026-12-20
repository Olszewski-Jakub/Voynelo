package com.sethlen.voynelo // pragma: allowlist secret

import com.sethlen.voynelo.shared.data.ScheduleRepository // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.DeparturesQuery // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetTripDetailFetchUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ScheduleDataSource // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.NearbyQuery // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.NearbyStopsResponse // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.RouteDetail // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ScheduleFetch // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.SearchResponse // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.StopDeparturesResponse // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.StopDetail // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.TripDetail // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.TripStopTime // pragma: allowlist secret
import com.sethlen.voynelo.ui.trip.TripDetailUiState // pragma: allowlist secret
import com.sethlen.voynelo.ui.trip.TripDetailViewModel // pragma: allowlist secret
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
class TripDetailViewModelTest {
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
    fun openedDateIsRequestedAndAChosenDateReloadsTheTrip() {
        val repository = FakeTripSchedule()
        val vm =
            TripDetailViewModel(
                getTripDetail = GetTripDetailFetchUseCase(repository),
                tripIdRaw = "xx-aurora.transit/schedules/aurora:bus1:wd:out",
                serviceDateRaw = "2026-12-18",
            )
        assertEquals("2026-12-18", repository.lastServiceDate)
        vm.setTripDate("2026-12-20")
        vm.showTripDate()

        assertEquals("2026-12-20", repository.lastServiceDate)
        val state = vm.state.value as TripDetailUiState.Content
        assertEquals("2026-12-20", state.trip.serviceDate)
    }

    @Test
    fun invalidDateDoesNotReplaceTheCurrentTrip() {
        val repository = FakeTripSchedule()
        val vm =
            TripDetailViewModel(
                getTripDetail = GetTripDetailFetchUseCase(repository),
                tripIdRaw = "xx-aurora.transit/schedules/aurora:bus1:wd:out",
                serviceDateRaw = "2026-12-18",
            )
        val queriesAfterOpen = repository.queryCount
        vm.setTripDate("18/12/2026")
        vm.showTripDate()

        assertEquals(queriesAfterOpen, repository.queryCount)
        assertEquals("Enter a date as YYYY-MM-DD.", vm.dateError.value)
        assertTrue(vm.state.value is TripDetailUiState.Content)
    }

    @Test
    fun loadMoreStopsAppendsTheNextPublishedPage() {
        val repository = FakeTripSchedule()
        repository.truncateFirstPage = true
        val vm =
            TripDetailViewModel(
                getTripDetail = GetTripDetailFetchUseCase(repository),
                tripIdRaw = "xx-aurora.transit/schedules/aurora:bus1:owl:out",
                serviceDateRaw = "2026-12-19",
            )
        val first = vm.state.value as TripDetailUiState.Content
        assertEquals(1, first.trip.stopTimes.size)
        assertTrue(first.trip.stopTimesTruncated)

        vm.loadMoreStops()

        assertEquals(1, repository.lastStopOffset)
        val loaded = vm.state.value as TripDetailUiState.Content
        assertEquals(listOf("College Green", "Temple Quay"), loaded.trip.stopTimes.map { it.name })
        assertTrue(!loaded.trip.stopTimesTruncated)
        assertTrue(!loaded.loadingMoreStops)
    }

    @Test
    fun cachedTripKeepsTheFetchTimestamp() {
        val repository = FakeTripSchedule(cached = true)
        val vm =
            TripDetailViewModel(
                getTripDetail = GetTripDetailFetchUseCase(repository),
                tripIdRaw = "xx-aurora.transit/schedules/aurora:bus1:wd:out",
                serviceDateRaw = "2026-12-18",
            )
        val state = vm.state.value as TripDetailUiState.Content
        assertTrue(state.fromCache)
        assertEquals(1_700_000_000_000L, state.fetchedAtEpochMs)
        assertEquals("2026-12-18", state.trip.serviceDate)
    }
}

private class FakeTripSchedule(
    private val cached: Boolean = false, // pragma: allowlist secret
) : ScheduleRepository {
    var lastServiceDate: String? = null
    var lastStopOffset: Int = 0
    var queryCount: Int = 0
    var truncateFirstPage: Boolean = false // pragma: allowlist secret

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
    ): Result<TripDetail> {
        queryCount += 1
        lastServiceDate = serviceDate
        lastStopOffset = stopOffset
        val stops =
            if (!truncateFirstPage) {
                emptyList()
            } else if (stopOffset == 0) {
                listOf(stop("college", "College Green", 1))
            } else {
                listOf(stop("quay", "Temple Quay", 2))
            }
        return Result.success(
            TripDetail(
                id = "xx-aurora.transit/schedules/aurora:bus1:wd:out",
                externalId = "aurora:bus1:wd:out",
                routeId = "xx-aurora.transit/schedules/aurora:bus1",
                serviceId = "aurora:weekday",
                providerId = "xx-aurora",
                feedId = "transit",
                snapshotId = "11111111-1111-1111-1111-111111111111",
                timeZone = "Europe/Dublin",
                serviceDate = serviceDate ?: "2026-12-19",
                stopTimes = stops,
                stopTimesTruncated = truncateFirstPage && stopOffset == 0,
            ),
        )
    }

    override suspend fun tripDetailFetch(
        providerId: String,
        feedId: String,
        externalId: String,
        serviceDate: String?,
        stopOffset: Int,
        shapeOffset: Int,
    ): Result<ScheduleFetch<TripDetail>> =
        tripDetail(providerId, feedId, externalId, serviceDate, stopOffset, shapeOffset).map { trip ->
            ScheduleFetch(
                trip,
                if (cached) ScheduleDataSource.CACHE else ScheduleDataSource.NETWORK,
                if (cached) 1_700_000_000_000L else 0L,
            )
        }

    private fun stop(
        id: String,
        name: String,
        sequence: Int,
    ): TripStopTime =
        TripStopTime(
            id = id,
            externalId = id,
            name = name,
            stopSequence = sequence,
        )

    override suspend fun stopDetail(
        providerId: String,
        feedId: String,
        externalId: String,
        routeOffset: Int,
    ): Result<StopDetail> = Result.failure(UnsupportedOperationException())

    override suspend fun stopDepartures(query: DeparturesQuery): Result<ScheduleFetch<StopDeparturesResponse>> =
        Result.failure(UnsupportedOperationException())
}
