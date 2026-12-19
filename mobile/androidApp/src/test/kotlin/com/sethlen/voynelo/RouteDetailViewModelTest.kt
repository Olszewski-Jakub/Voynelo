package com.sethlen.voynelo // pragma: allowlist secret

import com.sethlen.voynelo.shared.data.ScheduleRepository // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.DeparturesQuery // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetRouteDetailUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.NearbyQuery // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.NearbyStopsResponse // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.RouteDetail // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ScheduleDataSource // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ScheduleFetch // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.SearchResponse // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.StopDeparturesResponse // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.StopDetail // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.TripDetail // pragma: allowlist secret
import com.sethlen.voynelo.ui.route.RouteDetailUiState // pragma: allowlist secret
import com.sethlen.voynelo.ui.route.RouteDetailViewModel // pragma: allowlist secret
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

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun chosenDateRequestsThatRoutePattern() {
        val repository = FakeRouteSchedule()
        val vm =
            RouteDetailViewModel(
                getRouteDetail = GetRouteDetailUseCase(repository),
                routeIdRaw = "xx-aurora.transit/schedules/aurora:bus1",
            )
        assertEquals(null, repository.lastServiceDate)
        vm.setRouteDate("2026-12-18")
        vm.showRouteDate()

        assertEquals("2026-12-18", repository.lastServiceDate)
        val state = vm.state.value as RouteDetailUiState.Content
        assertEquals("2026-12-18", state.route.serviceDate)
    }

    @Test
    fun invalidDateDoesNotReplaceTheCurrentRoute() {
        val repository = FakeRouteSchedule()
        val vm =
            RouteDetailViewModel(
                getRouteDetail = GetRouteDetailUseCase(repository),
                routeIdRaw = "xx-aurora.transit/schedules/aurora:bus1",
            )
        val queriesAfterOpen = repository.queryCount
        vm.setRouteDate("18/12/2026")
        vm.showRouteDate()

        assertEquals(queriesAfterOpen, repository.queryCount)
        assertEquals("Enter a date as YYYY-MM-DD.", vm.dateError.value)
        assertTrue(vm.state.value is RouteDetailUiState.Content)
    }
}

private class FakeRouteSchedule : ScheduleRepository {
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
        Result.failure(UnsupportedOperationException())
}
