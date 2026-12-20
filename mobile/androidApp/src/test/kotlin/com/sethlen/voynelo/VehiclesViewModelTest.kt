package com.sethlen.voynelo // pragma: allowlist secret

import com.sethlen.voynelo.data.FreshnessKind // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.RealtimeRepository // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.RepositoryException // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.AppError // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetViewportVehiclesUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ServiceAlertsResponse // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.VehiclePosition // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.VehiclePositionsResponse // pragma: allowlist secret
import com.sethlen.voynelo.ui.vehicles.VehiclesUiState // pragma: allowlist secret
import com.sethlen.voynelo.ui.vehicles.VehiclesViewModel // pragma: allowlist secret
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
class VehiclesViewModelTest {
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
    fun contentShowsOnlyFiniteGpsVehiclesAndFreshness() {
        val repository =
            FakeRealtimeRepository(
                vehicles =
                    VehiclePositionsResponse(
                        providerId = "xx-aurora.transit",
                        feedId = "vehicle-positions",
                        freshness = "LIVE_OPERATOR",
                        sourceTimestamp = "2026-03-16T12:00:00Z",
                        receivedAt = "2026-03-16T12:00:01Z",
                        vehicles =
                            listOf(
                                VehiclePosition(
                                    entityId = "bus1",
                                    vehicleId = "aurora:vehicle:1001",
                                    vehicleLabel = "1001",
                                    lat = 53.3450,
                                    lon = -6.2580,
                                    freshness = "LIVE_OPERATOR",
                                ),
                                VehiclePosition(
                                    entityId = "bad",
                                    lat = Double.NaN,
                                    lon = 0.0,
                                    freshness = "LIVE_OPERATOR",
                                ),
                            ),
                        notes = listOf("Synthetic/demo protobuf only."), // pragma: allowlist secret
                    ),
            )
        val vm = VehiclesViewModel(GetViewportVehiclesUseCase(repository))
        val state = vm.state.value as VehiclesUiState.Content
        assertEquals(1, state.vehicles.size)
        assertEquals("aurora:vehicle:1001", state.vehicles.single().vehicleId)
        assertEquals(FreshnessKind.LIVE_OPERATOR, state.freshness)
        assertTrue(state.feedNote.contains("SYNTHETIC"))
        assertEquals(1, repository.requestedBboxes.size)
        assertTrue(repository.requestedBboxes.single().split(',').size == 4)
        assertEquals(53.3450, state.vehicles.single().lat, 0.0)
    }

    @Test
    fun loadedOperatorFeedIsPreferredOverAuroraDemo() {
        val repository =
            FakeRealtimeRepository(
                vehiclesByProvider =
                    mapOf(
                        "ie.nta" to
                            VehiclePositionsResponse(
                                providerId = "ie.nta",
                                feedId = "vehicle-positions",
                                freshness = "LIVE_OPERATOR",
                                sourceTimestamp = "2026-03-16T12:00:00Z",
                                vehicles =
                                    listOf(
                                        VehiclePosition(
                                            entityId = "nta-bus",
                                            vehicleId = "nta:1001",
                                            lat = 53.3499,
                                            lon = -6.2603,
                                            freshness = "LIVE_OPERATOR",
                                        ),
                                    ),
                            ),
                    ),
            )
        val vm = VehiclesViewModel(GetViewportVehiclesUseCase(repository))
        val state = vm.state.value as VehiclesUiState.Content
        assertEquals("ie.nta", state.providerId)
        assertEquals("nta:1001", state.vehicles.single().vehicleId)
        assertTrue(state.feedNote.contains("ie.nta"))
        assertEquals(1, repository.requestedBboxes.size)
    }

    @Test
    fun emptyWhenFeedHasNoGpsMarkers() {
        val repository =
            FakeRealtimeRepository(
                vehicles =
                    VehiclePositionsResponse(
                        providerId = "xx-aurora.transit",
                        feedId = "vehicle-positions",
                        freshness = "STALE",
                        vehicles = emptyList(),
                        notes = listOf("Feed marked STALE; vehicle markers withheld."),
                    ),
            )
        val vm = VehiclesViewModel(GetViewportVehiclesUseCase(repository))
        val state = vm.state.value as VehiclesUiState.Empty
        assertEquals(FreshnessKind.STALE, state.freshness)
        assertTrue(state.notes.any { it.contains("STALE") })
    }

    @Test
    fun mapViewportRefetchesVisibleBboxAndSkipsDuplicates() {
        val repository = FakeRealtimeRepository(vehicles = liveGpsVehicles())
        val vm = VehiclesViewModel(GetViewportVehiclesUseCase(repository))
        assertEquals(1, repository.requestedBboxes.size)

        vm.onMapViewport(53.33, -6.28, 53.36, -6.24)
        assertEquals(2, repository.requestedBboxes.size)
        assertEquals("53.33,-6.28,53.36,-6.24", repository.requestedBboxes.last())
        assertTrue(vm.state.value is VehiclesUiState.Content)

        vm.onMapViewport(53.33, -6.28, 53.36, -6.24)
        assertEquals(2, repository.requestedBboxes.size)
    }

    @Test
    fun oversizedViewportWithholdsMarkersWithoutInventingBbox() {
        val repository = FakeRealtimeRepository(vehicles = liveGpsVehicles())
        val vm = VehiclesViewModel(GetViewportVehiclesUseCase(repository))
        vm.onMapViewport(53.0, -6.0, 59.0, -6.0)
        val state = vm.state.value as VehiclesUiState.Empty
        assertTrue(state.feedNote.contains("5 degrees"))
        assertEquals(1, repository.requestedBboxes.size)
    }

    @Test
    fun offlineErrorSurfacesHonestly() {
        val repository =
            FakeRealtimeRepository(
                vehiclesError = RepositoryException(AppError.Network("unreachable")),
            )
        val vm = VehiclesViewModel(GetViewportVehiclesUseCase(repository))
        val state = vm.state.value as VehiclesUiState.Error
        assertTrue(state.offline)
        assertTrue(state.error is AppError.Network)
    }

    private fun liveGpsVehicles() =
        VehiclePositionsResponse(
            providerId = "xx-aurora.transit",
            feedId = "vehicle-positions",
            freshness = "LIVE_OPERATOR",
            sourceTimestamp = "2026-03-16T12:00:00Z",
            vehicles =
                listOf(
                    VehiclePosition(
                        entityId = "bus1",
                        vehicleId = "aurora:vehicle:1001",
                        lat = 53.3450,
                        lon = -6.2580,
                        freshness = "LIVE_OPERATOR",
                    ),
                ),
        )
}

private class FakeRealtimeRepository(
    private val vehicles: VehiclePositionsResponse? = null, // pragma: allowlist secret
    private val vehiclesByProvider: Map<String, VehiclePositionsResponse> = emptyMap(),
    private val vehiclesError: Throwable? = null, // pragma: allowlist secret
) : RealtimeRepository {
    val requestedBboxes = mutableListOf<String>()

    override suspend fun vehiclePositions(
        providerId: String,
        feedId: String,
    ): Result<VehiclePositionsResponse> = Result.failure(RepositoryException(AppError.Unknown("feed vehicles unused")))

    override suspend fun serviceAlerts(
        providerId: String,
        feedId: String,
    ): Result<ServiceAlertsResponse> = Result.failure(RepositoryException(AppError.Unknown("alerts unused")))

    override suspend fun vehiclePositionsInBbox(
        bbox: String,
        routeId: String?,
    ): Result<com.sethlen.voynelo.shared.domain.BboxVehiclePositionsResponse> { // pragma: allowlist secret
        requestedBboxes += bbox
        if (vehiclesError != null) return Result.failure(vehiclesError)
        val preferred = vehiclesByProvider["ie.nta"]
        val source = preferred ?: vehicles
            ?: return Result.failure(RepositoryException(AppError.Unknown("no vehicles stub"))) // pragma: allowlist secret
        return Result.success(source.toBbox(bbox))
    }
}

private fun VehiclePositionsResponse.toBbox(
    bbox: String,
): com.sethlen.voynelo.shared.domain.BboxVehiclePositionsResponse = // pragma: allowlist secret
    com.sethlen.voynelo.shared.domain.BboxVehiclePositionsResponse( // pragma: allowlist secret
        bbox = bbox,
        freshness = freshness,
        vehicles =
            vehicles.map { vehicle ->
                com.sethlen.voynelo.shared.domain.BboxVehiclePosition( // pragma: allowlist secret
                    providerId = providerId,
                    feedId = feedId,
                    entityId = vehicle.entityId,
                    tripId = vehicle.tripId,
                    routeId = vehicle.routeId,
                    vehicleId = vehicle.vehicleId,
                    vehicleLabel = vehicle.vehicleLabel,
                    lat = vehicle.lat,
                    lon = vehicle.lon,
                    bearing = vehicle.bearing,
                    currentStopSequence = vehicle.currentStopSequence,
                    stopId = vehicle.stopId,
                    currentStatus = vehicle.currentStatus,
                    freshness = vehicle.freshness,
                    sourceTimestamp = vehicle.sourceTimestamp,
                )
            },
        feeds =
            listOf(
                com.sethlen.voynelo.shared.domain.RealtimeFeedSummary( // pragma: allowlist secret
                    providerId = providerId,
                    feedId = feedId,
                    freshness = freshness,
                    sourceTimestamp = sourceTimestamp,
                    receivedAt = receivedAt,
                ),
            ),
        notes = notes,
    )
