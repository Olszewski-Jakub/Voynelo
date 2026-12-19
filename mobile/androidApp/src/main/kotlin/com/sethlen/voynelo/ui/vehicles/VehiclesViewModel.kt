package com.sethlen.voynelo.ui.vehicles // pragma: allowlist secret

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sethlen.voynelo.data.DemoRealtimeFeeds // pragma: allowlist secret
import com.sethlen.voynelo.data.FreshnessKind // pragma: allowlist secret
import com.sethlen.voynelo.data.RealtimeFeedResolver // pragma: allowlist secret
import com.sethlen.voynelo.data.parseFreshness // pragma: allowlist secret
import com.sethlen.voynelo.data.schedule.DemoPins // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.AppError // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetViewportVehiclesUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.VehiclePosition // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ViewportBbox // pragma: allowlist secret
import com.sethlen.voynelo.ui.isOffline // pragma: allowlist secret
import com.sethlen.voynelo.ui.nearby.toAppError // pragma: allowlist secret
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface VehiclesUiState {
    data object Loading : VehiclesUiState

    data class Empty(
        val feedLabel: String,
        val feedNote: String,
        val freshness: FreshnessKind,
        val notes: List<String>,
        val sourceTimestamp: String?,
        val receivedAt: String?,
    ) : VehiclesUiState

    data class Error(
        val error: AppError,
        val offline: Boolean,
        val feedLabel: String,
    ) : VehiclesUiState

    data class Content(
        val feedLabel: String,
        val feedNote: String,
        val providerId: String,
        val feedId: String,
        val freshness: FreshnessKind,
        val vehicles: List<VehiclePosition>,
        val notes: List<String>,
        val sourceTimestamp: String?,
        val receivedAt: String?,
        val showStaleBanner: Boolean,
    ) : VehiclesUiState
}

class VehiclesViewModel(
    private val getViewportVehicles: GetViewportVehiclesUseCase,
) : ViewModel() {
    private val resolver = RealtimeFeedResolver(getViewportVehicles)

    private val _state = MutableStateFlow<VehiclesUiState>(VehiclesUiState.Loading)
    val state: StateFlow<VehiclesUiState> = _state.asStateFlow()
    private var lastBbox: String? = null

    init {
        refresh()
    }

    fun onMapViewport(
        minLat: Double,
        minLon: Double,
        maxLat: Double,
        maxLon: Double,
    ) {
        val bbox = ViewportBbox.fromVisibleRegion(minLat, minLon, maxLat, maxLon)
        if (bbox == null) {
            _state.value =
                VehiclesUiState.Empty(
                    feedLabel = DemoRealtimeFeeds.vehicles.label,
                    feedNote = "Zoom in to load vehicles for this viewport. The API bbox span is capped at 5 degrees.",
                    freshness = FreshnessKind.UNKNOWN,
                    notes = emptyList(),
                    sourceTimestamp = null,
                    receivedAt = null,
                )
            lastBbox = null
            return
        }
        if (bbox == lastBbox) return
        load(bbox, showLoading = false) // pragma: allowlist secret
    }

    fun refresh() {
        load(lastBbox, showLoading = true)
    }

    private fun load(
        bbox: String?,
        showLoading: Boolean,
    ) {
        viewModelScope.launch {
            if (showLoading) {
                _state.value = VehiclesUiState.Loading
            }
            val queryBbox =
                bbox
                    ?: ViewportBbox.around(
                        DemoPins.CollegeGreen.lat,
                        DemoPins.CollegeGreen.lon,
                        VIEWPORT_RADIUS_M,
                    )
            lastBbox = queryBbox
            resolver
                .resolveLiveVehicles(
                    lat = DemoPins.CollegeGreen.lat,
                    lon = DemoPins.CollegeGreen.lon,
                    radiusM = VIEWPORT_RADIUS_M,
                    bbox = queryBbox,
                ).fold(
                onSuccess = { resolved ->
                    val feed = resolved.feed
                    val response = resolved.response
                    // Defence in depth: SharedSdk already drops non-GPS rows; never invent coords.
                    val withGps =
                        response.vehicles.filter { vehicle ->
                            vehicle.lat.isFinite() && vehicle.lon.isFinite()
                        }
                    val freshness = parseFreshness(response.freshness)
                    if (withGps.isEmpty()) {
                        _state.value =
                            VehiclesUiState.Empty(
                                feedLabel = feed.label,
                                feedNote = feed.note,
                                freshness = freshness,
                                notes = response.notes,
                                sourceTimestamp = response.sourceTimestamp,
                                receivedAt = response.receivedAt,
                            )
                    } else {
                        val rowStale =
                            withGps.any { parseFreshness(it.freshness) == FreshnessKind.STALE }
                        _state.value =
                            VehiclesUiState.Content(
                                feedLabel = feed.label,
                                feedNote = feed.note,
                                providerId = response.providerId,
                                feedId = response.feedId,
                                freshness = freshness,
                                vehicles = withGps,
                                notes = response.notes,
                                sourceTimestamp = response.sourceTimestamp,
                                receivedAt = response.receivedAt,
                                showStaleBanner = freshness == FreshnessKind.STALE || rowStale,
                            )
                    }
                },
                onFailure = { throwable ->
                    val error = throwable.toAppError()
                    _state.value =
                        VehiclesUiState.Error(
                            error = error,
                            offline = error.isOffline(),
                            feedLabel = DemoRealtimeFeeds.vehicles.label,
                        )
                },
            )
        }
    }

    companion object {
        const val VIEWPORT_RADIUS_M: Int = 4000
    }
}
