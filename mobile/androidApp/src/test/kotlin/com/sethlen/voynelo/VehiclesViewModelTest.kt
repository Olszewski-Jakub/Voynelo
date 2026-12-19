package com.sethlen.voynelo // pragma: allowlist secret

import com.sethlen.voynelo.data.FreshnessKind // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.RealtimeRepository // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.RepositoryException // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.AppError // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetVehiclePositionsUseCase // pragma: allowlist secret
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
        val vm = VehiclesViewModel(GetVehiclePositionsUseCase(repository))
        val state = vm.state.value as VehiclesUiState.Content
        assertEquals(1, state.vehicles.size)
        assertEquals("aurora:vehicle:1001", state.vehicles.single().vehicleId)
        assertEquals(FreshnessKind.LIVE_OPERATOR, state.freshness)
        assertTrue(state.feedNote.contains("SYNTHETIC"))
        assertEquals(listOf("ie.nta", "xx-aurora.transit"), repository.requestedProviders)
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
        val vm = VehiclesViewModel(GetVehiclePositionsUseCase(repository))
        val state = vm.state.value as VehiclesUiState.Content
        assertEquals("ie.nta", state.providerId)
        assertEquals("nta:1001", state.vehicles.single().vehicleId)
        assertTrue(state.feedNote.contains("ie.nta"))
        assertEquals(listOf("ie.nta"), repository.requestedProviders)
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
        val vm = VehiclesViewModel(GetVehiclePositionsUseCase(repository))
        val state = vm.state.value as VehiclesUiState.Empty
        assertEquals(FreshnessKind.STALE, state.freshness)
        assertTrue(state.notes.any { it.contains("STALE") })
    }

    @Test
    fun offlineErrorSurfacesHonestly() {
        val repository =
            FakeRealtimeRepository(
                vehiclesError = RepositoryException(AppError.Network("unreachable")),
            )
        val vm = VehiclesViewModel(GetVehiclePositionsUseCase(repository))
        val state = vm.state.value as VehiclesUiState.Error
        assertTrue(state.offline)
        assertTrue(state.error is AppError.Network)
    }
}

private class FakeRealtimeRepository(
    private val vehicles: VehiclePositionsResponse? = null, // pragma: allowlist secret
    private val vehiclesByProvider: Map<String, VehiclePositionsResponse> = emptyMap(),
    private val vehiclesError: Throwable? = null, // pragma: allowlist secret
    private val alerts: ServiceAlertsResponse? = null, // pragma: allowlist secret
    private val alertsError: Throwable? = null, // pragma: allowlist secret
) : RealtimeRepository {
    val requestedProviders = mutableListOf<String>()

    override suspend fun vehiclePositions(
        providerId: String,
        feedId: String,
    ): Result<VehiclePositionsResponse> {
        requestedProviders += providerId
        return when {
            vehiclesError != null -> Result.failure(vehiclesError)
            vehiclesByProvider.containsKey(providerId) -> Result.success(vehiclesByProvider.getValue(providerId))
            providerId == "ie.nta" ->
                Result.success(
                    VehiclePositionsResponse(
                        providerId = providerId,
                        feedId = feedId,
                        freshness = "UNKNOWN",
                        notes =
                            listOf(
                                "No GTFS-RT vehicle-positions feed loaded for this provider/feed.",
                                "Live NTA polling is disabled; synthetic local packs only.",
                            ),
                    ),
                )
            vehicles != null -> Result.success(vehicles)
            else -> Result.failure(RepositoryException(AppError.Unknown("no vehicles stub"))) // pragma: allowlist secret
        }
    }

    override suspend fun serviceAlerts(
        providerId: String,
        feedId: String,
    ): Result<ServiceAlertsResponse> =
        when {
            alertsError != null -> Result.failure(alertsError)
            alerts != null -> Result.success(alerts)
            else -> Result.failure(RepositoryException(AppError.Unknown("no alerts stub"))) // pragma: allowlist secret
        }
}
