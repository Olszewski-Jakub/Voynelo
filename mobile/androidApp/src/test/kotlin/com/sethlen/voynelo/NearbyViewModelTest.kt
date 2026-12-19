package com.sethlen.voynelo // pragma: allowlist secret

import com.sethlen.voynelo.data.schedule.DemoPins // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.RealtimeRepository // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.RepositoryException // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.ScheduleRepository // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.local.InMemoryFavouritesRepository // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.AppError // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.DeparturesQuery // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetNearbyStopsUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetViewportVehiclesUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.NearbyQuery // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.NearbyStop // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.NearbyStopsResponse // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.RouteDetail // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ScheduleDataSource // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ScheduleFetch // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.SearchResponse // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ServiceAlertsResponse // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.StopDeparturesResponse // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.VehiclePosition // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.VehiclePositionsResponse // pragma: allowlist secret
import com.sethlen.voynelo.ui.nearby.NearbyUiState // pragma: allowlist secret
import com.sethlen.voynelo.ui.nearby.NearbyVehiclesState // pragma: allowlist secret
import com.sethlen.voynelo.ui.nearby.NearbyViewMode // pragma: allowlist secret
import com.sethlen.voynelo.ui.nearby.NearbyViewModel // pragma: allowlist secret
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
class NearbyViewModelTest {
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
    fun listModeDoesNotTouchVehicleFeed() {
        val realtime = FakeRealtime(Result.success(liveVehicles()))
        val vm = viewModel(realtime = realtime)

        val state = vm.state.value as NearbyUiState.Content
        assertEquals(NearbyViewMode.LIST, state.mode)
        assertEquals(NearbyVehiclesState.NotRequested, state.vehicles)
        assertEquals(0, realtime.calls)
    }

    @Test
    fun mapModeExposesStopMarkersAtPublishedCoordinatesOnly() {
        val vm = viewModel(realtime = FakeRealtime(Result.success(liveVehicles())))

        vm.toggleMode()

        val state = vm.state.value as NearbyUiState.Content
        assertEquals(NearbyViewMode.MAP, state.mode)
        assertEquals(2, state.stops.size)
        assertEquals(listOf("aurora:stop:college-green"), state.stopMarkers.map { it.id })
        assertEquals(53.34440, state.pinLat, 0.0)
        assertEquals(-6.25970, state.pinLon, 0.0)
    }

    @Test
    fun mapModeShowsOnlyFiniteGpsVehiclesAndFetchesOnce() {
        val realtime = FakeRealtime(Result.success(liveVehicles()))
        val vm = viewModel(realtime = realtime)

        vm.setMode(NearbyViewMode.MAP)
        vm.setMode(NearbyViewMode.LIST)
        vm.setMode(NearbyViewMode.MAP)

        val vehicles = (vm.state.value as NearbyUiState.Content).vehicles as NearbyVehiclesState.Shown
        assertEquals(listOf("bus1"), vehicles.markers.map { it.entityId })
        assertEquals(1, realtime.calls)
    }

    @Test
    fun vehicleFeedFailureKeepsStopsAndShowsNoVehicleMarkers() {
        val realtime = FakeRealtime(Result.failure(RepositoryException(AppError.Network("unreachable"))))
        val vm = viewModel(realtime = realtime)

        vm.setMode(NearbyViewMode.MAP)

        val state = vm.state.value as NearbyUiState.Content
        assertEquals(1, state.stopMarkers.size)
        val vehicles = state.vehicles as NearbyVehiclesState.Unavailable
        assertTrue(vehicles.offline)
    }

    @Test
    fun staleScheduleCacheStillFlagsStaleInMapMode() {
        val vm =
            viewModel(
                source = ScheduleDataSource.STALE,
                realtime = FakeRealtime(Result.success(liveVehicles())),
            )

        vm.setMode(NearbyViewMode.MAP)

        val state = vm.state.value as NearbyUiState.Content
        assertTrue(state.stale)
        assertEquals(NearbyViewMode.MAP, state.mode)
    }

    @Test
    fun refreshInMapModeRefetchesVehiclesOnce() {
        val realtime = FakeRealtime(Result.success(liveVehicles()))
        val vm = viewModel(realtime = realtime)
        vm.setMode(NearbyViewMode.MAP)

        vm.refresh()

        assertEquals(2, realtime.calls)
        assertTrue((vm.state.value as NearbyUiState.Content).vehicles is NearbyVehiclesState.Shown)
    }

    @Test
    fun mapViewportRefetchesVisibleBboxAndWithholdsOversizedSpan() {
        val realtime = FakeRealtime(Result.success(liveVehicles()))
        val vm = viewModel(realtime = realtime)
        vm.setMode(NearbyViewMode.MAP)
        assertEquals(1, realtime.calls)

        vm.onMapViewport(53.33, -6.28, 53.36, -6.24)
        assertEquals(2, realtime.calls)
        assertEquals("53.33,-6.28,53.36,-6.24", realtime.requestedBboxes.last())
        assertTrue((vm.state.value as NearbyUiState.Content).vehicles is NearbyVehiclesState.Shown)

        vm.onMapViewport(53.33, -6.28, 53.36, -6.24)
        assertEquals(2, realtime.calls)

        vm.onMapViewport(53.0, -6.0, 59.0, -6.0)
        val withheld = (vm.state.value as NearbyUiState.Content).vehicles as NearbyVehiclesState.Withheld
        assertTrue(withheld.reason.contains("5 degrees"))
        assertEquals(2, realtime.calls)
    }

    @Test
    fun operatorNearbyDoesNotOverlayAuroraVehiclesWhenOperatorFeedUnloaded() {
        val realtime =
            FakeRealtime(
                vehicles = Result.success(liveVehicles()),
                unloadedProviders = setOf("ie.nta"),
            )
        val vm =
            NearbyViewModel(
                getNearbyStops = GetNearbyStopsUseCase(FakeSchedule(ScheduleDataSource.NETWORK, operatorStops = true)),
                favouritesRepository = InMemoryFavouritesRepository(),
                getViewportVehicles = GetViewportVehiclesUseCase(realtime),
            )

        vm.setMode(NearbyViewMode.MAP)

        val state = vm.state.value as NearbyUiState.Content
        assertEquals(1, realtime.calls)
        assertTrue(state.vehicles is NearbyVehiclesState.Withheld)
        assertTrue((state.vehicles as NearbyVehiclesState.Withheld).reason.contains("not overlaid"))
    }

    @Test
    fun nearbyPinNoteKeepsSyntheticPackLabelWhenResultsAreDemoProviders() {
        val vm = viewModel(realtime = FakeRealtime(Result.success(liveVehicles())))
        val state = vm.state.value as NearbyUiState.Content
        assertEquals("College Green (demo origin)", state.pinLabel)
        assertTrue(state.pinNote.contains("Fixed demo pin — not live GPS."))
        assertTrue(state.pinNote.contains("Labelled synthetic demo pack"))
    }

    @Test
    fun nearbyPinNoteDoesNotCallPublishedOperatorStopsSynthetic() {
        val vm =
            NearbyViewModel(
                getNearbyStops = GetNearbyStopsUseCase(FakeSchedule(ScheduleDataSource.NETWORK, operatorStops = true)),
                favouritesRepository = InMemoryFavouritesRepository(),
                getViewportVehicles = GetViewportVehiclesUseCase(FakeRealtime(Result.success(liveVehicles()))),
            )
        val state = vm.state.value as NearbyUiState.Content
        assertEquals("College Green (demo origin)", state.pinLabel)
        assertTrue(state.pinNote.contains("Fixed demo pin — not live GPS."))
        assertTrue(state.pinNote.contains("Published operator schedule"))
        assertFalse(state.pinNote.contains("synthetic", ignoreCase = true)) // pragma: allowlist secret
    }

    @Test
    fun nearbySearchUsesTheSharedRadius() {
        val schedule = FakeSchedule(ScheduleDataSource.NETWORK, operatorStops = false) // pragma: allowlist secret
        val vm = NearbyViewModel(
            getNearbyStops = GetNearbyStopsUseCase(schedule),
            favouritesRepository = InMemoryFavouritesRepository(),
            getViewportVehicles = GetViewportVehiclesUseCase(FakeRealtime(Result.success(liveVehicles()))),
        )
        val state = vm.state.value as NearbyUiState.Content
        assertEquals(NearbyQuery.DEFAULT_RADIUS_M, schedule.lastQuery?.radiusM)
        assertEquals(2000, state.radiusM)
    }

    @Test
    fun setOriginSwitchesQueryPinWithoutInventingCoordinates() {
        val vm = viewModel(realtime = FakeRealtime(Result.success(liveVehicles())))
        val harbour = DemoPins.Harbour
        vm.setOrigin(harbour, usingDevice = true) // pragma: allowlist secret
        val state = vm.state.value as NearbyUiState.Content
        assertEquals(harbour.lat, state.pinLat, 0.0)
        assertEquals(harbour.lon, state.pinLon, 0.0)
        assertEquals(harbour.label, state.pinLabel)
        assertTrue(state.usingDeviceOrigin)
    }

    private fun viewModel(
        source: ScheduleDataSource = ScheduleDataSource.NETWORK,
        realtime: FakeRealtime,
    ) = NearbyViewModel(
        getNearbyStops = GetNearbyStopsUseCase(FakeSchedule(source, operatorStops = false)), // pragma: allowlist secret
        favouritesRepository = InMemoryFavouritesRepository(),
        getViewportVehicles = GetViewportVehiclesUseCase(realtime),
    )

    private fun liveVehicles() =
        VehiclePositionsResponse(
            providerId = "xx-aurora.transit",
            feedId = "vehicle-positions",
            freshness = "LIVE_OPERATOR",
            sourceTimestamp = "2026-03-16T12:00:00Z",
            vehicles =
                listOf(
                    VehiclePosition(entityId = "bus1", lat = 53.3450, lon = -6.2580, freshness = "LIVE_OPERATOR"),
                    VehiclePosition(entityId = "noGps", lat = Double.NaN, lon = Double.NaN, freshness = "LIVE_OPERATOR"),
                ),
        )
}

private class FakeSchedule(
    private val source: ScheduleDataSource,
    private val operatorStops: Boolean,
) : ScheduleRepository {
    var lastQuery: NearbyQuery? = null

    override suspend fun nearbyStops(query: NearbyQuery): Result<ScheduleFetch<NearbyStopsResponse>> {
        lastQuery = query
        val providerId = if (operatorStops) "ie.nta" else "xx-aurora.transit"
        val collegeName = if (operatorStops) "College Green" else "College Green (synthetic)"
        return Result.success(
            ScheduleFetch(
                data =
                    NearbyStopsResponse(
                        lat = query.lat,
                        lon = query.lon,
                        radiusM = query.radiusM,
                        stops =
                            listOf(
                                NearbyStop(
                                    id = if (operatorStops) "ie.nta:stop:college-green" else "aurora:stop:college-green",
                                    externalId = "college-green",
                                    name = collegeName,
                                    lat = 53.34440,
                                    lon = -6.25970,
                                    distanceM = 0.0,
                                    providerId = providerId,
                                    feedId = "static",
                                ),
                                NearbyStop(
                                    id = if (operatorStops) "ie.nta:stop:no-coords" else "aurora:stop:no-coords",
                                    externalId = "no-coords",
                                    name = if (operatorStops) "Unmapped stop" else "Unmapped stop (synthetic)",
                                    distanceM = 120.0,
                                    providerId = providerId,
                                    feedId = "static",
                                ),
                            ),
                    ),
                source = source,
                fetchedAtEpochMs = 0L,
            ),
        )
    }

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
    ): Result<com.sethlen.voynelo.shared.domain.TripDetail> = // pragma: allowlist secret
        Result.failure(UnsupportedOperationException())

    override suspend fun stopDetail(
        providerId: String,
        feedId: String,
        externalId: String,
        routeOffset: Int,
    ): Result<com.sethlen.voynelo.shared.domain.StopDetail> = // pragma: allowlist secret
        Result.failure(UnsupportedOperationException())

    override suspend fun stopDepartures(query: DeparturesQuery): Result<ScheduleFetch<StopDeparturesResponse>> =
        Result.failure(UnsupportedOperationException())
}

private class FakeRealtime(
    private val vehicles: Result<VehiclePositionsResponse>,
    private val unloadedProviders: Set<String> = emptySet(),
) : RealtimeRepository {
    var calls = 0
    val requestedBboxes = mutableListOf<String>()

    override suspend fun vehiclePositions(
        providerId: String,
        feedId: String,
    ): Result<VehiclePositionsResponse> = Result.failure(UnsupportedOperationException())

    override suspend fun serviceAlerts(
        providerId: String,
        feedId: String,
    ): Result<ServiceAlertsResponse> = Result.failure(UnsupportedOperationException())

    override suspend fun vehiclePositionsInBbox(
        bbox: String,
        routeId: String?,
    ): Result<com.sethlen.voynelo.shared.domain.BboxVehiclePositionsResponse> { // pragma: allowlist secret
        calls++
        requestedBboxes += bbox
        return vehicles.map { response ->
            val feeds =
                if ("ie.nta" in unloadedProviders) {
                    listOf(
                        com.sethlen.voynelo.shared.domain.RealtimeFeedSummary( // pragma: allowlist secret
                            providerId = "xx-aurora.transit",
                            feedId = "vehicle-positions",
                            freshness = response.freshness,
                            sourceTimestamp = response.sourceTimestamp,
                            receivedAt = response.receivedAt,
                        ),
                    )
                } else {
                    listOf(
                        com.sethlen.voynelo.shared.domain.RealtimeFeedSummary( // pragma: allowlist secret
                            providerId = response.providerId,
                            feedId = response.feedId,
                            freshness = response.freshness,
                            sourceTimestamp = response.sourceTimestamp,
                            receivedAt = response.receivedAt,
                        ),
                    )
                }
            com.sethlen.voynelo.shared.domain.BboxVehiclePositionsResponse( // pragma: allowlist secret
                bbox = bbox,
                freshness = response.freshness,
                vehicles =
                    response.vehicles.map { vehicle ->
                        com.sethlen.voynelo.shared.domain.BboxVehiclePosition( // pragma: allowlist secret
                            providerId = if ("ie.nta" in unloadedProviders) "xx-aurora.transit" else response.providerId,
                            feedId = response.feedId,
                            entityId = vehicle.entityId,
                            lat = vehicle.lat,
                            lon = vehicle.lon,
                            freshness = vehicle.freshness,
                            sourceTimestamp = vehicle.sourceTimestamp,
                        )
                    },
                feeds = feeds,
                notes = response.notes,
            )
        }
    }
}
