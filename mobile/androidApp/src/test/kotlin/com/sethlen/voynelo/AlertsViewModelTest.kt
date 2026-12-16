package com.sethlen.voynelo // pragma: allowlist secret

import com.sethlen.voynelo.data.FreshnessKind // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.RealtimeRepository // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.RepositoryException // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.AppError // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetServiceAlertsUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ServiceAlert // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ServiceAlertsResponse // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.VehiclePositionsResponse // pragma: allowlist secret
import com.sethlen.voynelo.ui.alerts.AlertsUiState // pragma: allowlist secret
import com.sethlen.voynelo.ui.alerts.AlertsViewModel // pragma: allowlist secret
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
class AlertsViewModelTest {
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
    fun contentMapsAlertsWithoutInventingData() {
        val repository =
            AlertsFakeRealtimeRepository(
                alerts =
                    ServiceAlertsResponse(
                        providerId = "xx-aurora.transit",
                        feedId = "service-alerts",
                        freshness = "LIVE_OPERATOR",
                        alerts =
                            listOf(
                                ServiceAlert(
                                    entityId = "alert1",
                                    cause = "CONSTRUCTION",
                                    effect = "STOP_MOVED",
                                    headerText = "Harbour works",
                                    descriptionText = "Temporary stop relocation",
                                    routeIds = listOf("xx-aurora.transit/schedules/aurora:bus1"),
                                    freshness = "LIVE_OPERATOR",
                                ),
                            ),
                        notes = listOf("Synthetic/demo protobuf only."), // pragma: allowlist secret
                    ),
            )
        val vm = AlertsViewModel(GetServiceAlertsUseCase(repository))
        val state = vm.state.value as AlertsUiState.Content
        assertEquals(1, state.alerts.size)
        assertEquals("Harbour works", state.alerts.single().headerText)
        assertEquals(FreshnessKind.LIVE_OPERATOR, state.freshness)
        assertTrue(state.feedNote.contains("SYNTHETIC"))
    }

    @Test
    fun emptyStateWhenNoAlerts() {
        val repository =
            AlertsFakeRealtimeRepository(
                alerts =
                    ServiceAlertsResponse(
                        providerId = "xx-aurora.transit",
                        feedId = "service-alerts",
                        freshness = "LIVE_OPERATOR",
                        alerts = emptyList(),
                        notes = listOf("No active alerts in synthetic feed."),
                    ),
            )
        val vm = AlertsViewModel(GetServiceAlertsUseCase(repository))
        val state = vm.state.value as AlertsUiState.Empty
        assertEquals(FreshnessKind.LIVE_OPERATOR, state.freshness)
        assertTrue(state.notes.isNotEmpty())
    }

    @Test
    fun offlineErrorSurfacesHonestly() {
        val repository =
            AlertsFakeRealtimeRepository(
                alertsError = RepositoryException(AppError.Offline("device offline")),
            )
        val vm = AlertsViewModel(GetServiceAlertsUseCase(repository))
        val state = vm.state.value as AlertsUiState.Error
        assertTrue(state.offline)
        assertTrue(state.error is AppError.Offline)
    }
}

private class AlertsFakeRealtimeRepository(
    private val alerts: ServiceAlertsResponse? = null, // pragma: allowlist secret
    private val alertsError: Throwable? = null,
) : RealtimeRepository {
    override suspend fun vehiclePositions(
        providerId: String,
        feedId: String,
    ): Result<VehiclePositionsResponse> =
        Result.failure(RepositoryException(AppError.Unknown("vehicles unused")))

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
