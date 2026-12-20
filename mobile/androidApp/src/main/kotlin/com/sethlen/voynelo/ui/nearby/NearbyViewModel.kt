package com.sethlen.voynelo.ui.nearby // pragma: allowlist secret

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sethlen.voynelo.data.RealtimeFeedResolver // pragma: allowlist secret
import com.sethlen.voynelo.data.schedule.DemoPins // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.RepositoryException // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.local.FavouritesRepository // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.AppError // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetNearbyStopsUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetViewportVehiclesUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.NearbyQuery // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.NearbyStop // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ScheduleDataSource // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.RealtimeFeedProbe // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ScheduleHonesty // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ViewportBbox // pragma: allowlist secret
import com.sethlen.voynelo.ui.isOffline // pragma: allowlist secret
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class NearbyViewMode {
    LIST,
    MAP,
}

sealed interface NearbyUiState {
    data object Loading : NearbyUiState

    data class Empty(
        val pinLabel: String,
        val offline: Boolean,
    ) : NearbyUiState

    data class Error(
        val error: AppError,
        val offline: Boolean,
    ) : NearbyUiState

    data class Content(
        val stops: List<NearbyStop>,
        val pinLabel: String,
        val pinNote: String,
        val pinLat: Double,
        val pinLon: Double,
        val radiusM: Int,
        val favouriteIds: Set<String>,
        val mode: NearbyViewMode,
        val fromCache: Boolean,
        val stale: Boolean = false, // pragma: allowlist secret
        val offline: Boolean = false, // pragma: allowlist secret
        val usingDeviceOrigin: Boolean = false, // pragma: allowlist secret
        val vehicles: NearbyVehiclesState = NearbyVehiclesState.NotRequested,
    ) : NearbyUiState {
        val stopMarkers: List<StopMarker> get() = nearbyStopMarkers(stops)
    }
}

class NearbyViewModel(
    private val getNearbyStops: GetNearbyStopsUseCase,
    private val favouritesRepository: FavouritesRepository,
    private val getViewportVehicles: GetViewportVehiclesUseCase,
) : ViewModel() {
    private var pin: DemoPins.Pin = DemoPins.CollegeGreen
    private var usingDeviceOrigin: Boolean = false // pragma: allowlist secret
    private val vehicleResolver = RealtimeFeedResolver(getViewportVehicles)

    private val _state = MutableStateFlow<NearbyUiState>(NearbyUiState.Loading)
    val state: StateFlow<NearbyUiState> = _state.asStateFlow()

    private var mode: NearbyViewMode = NearbyViewMode.LIST
    private var vehicles: NearbyVehiclesState = NearbyVehiclesState.NotRequested
    private var vehiclesJob: Job? = null
    private var lastVehicleBbox: String? = null
    private var lastVisibleBounds: VisibleVehicleBounds? = null

    init {
        refresh()
    }

    /** Update the nearby query origin. Device fixes must be finite and are never invented. */
    fun setOrigin(
        next: DemoPins.Pin,
        usingDevice: Boolean,
    ) {
        require(next.lat.isFinite() && next.lon.isFinite()) { "Origin coordinates must be finite" }
        pin = next
        usingDeviceOrigin = usingDevice
        refresh()
    }

    fun refresh() {
        val query = NearbyQuery(lat = pin.lat, lon = pin.lon, radiusM = NearbyQuery.DEFAULT_RADIUS_M, limit = 50)
        viewModelScope.launch {
            _state.value = NearbyUiState.Loading
            vehicles = NearbyVehiclesState.NotRequested
            lastVehicleBbox = null
            lastVisibleBounds = null
            val favourites = favouritesRepository.listStops().map { it.stopId }.toSet()
            getNearbyStops(query).fold(
                onSuccess = { fetch ->
                    if (fetch.data.stops.isEmpty()) {
                        _state.value =
                            NearbyUiState.Empty(
                                pinLabel = pin.label,
                                offline =
                                    fetch.source == ScheduleDataSource.CACHE ||
                                        fetch.source == ScheduleDataSource.STALE,
                            )
                    } else {
                        _state.value =
                            NearbyUiState.Content(
                                stops = fetch.data.stops,
                                pinLabel = pin.label,
                                pinNote =
                                    ScheduleHonesty.nearbyOriginNote(
                                        usingDeviceOrigin = usingDeviceOrigin,
                                        baseNote = pin.note,
                                        providerIds = fetch.data.stops.map { it.providerId },
                                    ),
                                pinLat = pin.lat,
                                pinLon = pin.lon,
                                radiusM = fetch.data.radiusM,
                                favouriteIds = favourites,
                                mode = mode,
                                fromCache = fetch.source == ScheduleDataSource.CACHE,
                                stale = fetch.source == ScheduleDataSource.STALE,
                                usingDeviceOrigin = usingDeviceOrigin,
                            )
                        if (mode == NearbyViewMode.MAP) loadVehicles()
                    }
                },
                onFailure = { throwable ->
                    val error = throwable.toAppError()
                    _state.value =
                        NearbyUiState.Error(
                            error = error,
                            offline = error.isOffline(),
                        )
                },
            )
        }
    }

    fun toggleMode() {
        setMode(
            when (mode) {
                NearbyViewMode.LIST -> NearbyViewMode.MAP
                NearbyViewMode.MAP -> NearbyViewMode.LIST
            },
        )
    }

    fun setMode(newMode: NearbyViewMode) {
        mode = newMode
        _state.update { current ->
            when (current) {
                is NearbyUiState.Content -> current.copy(mode = mode)
                else -> current
            }
        }
        if (mode == NearbyViewMode.MAP && vehicles == NearbyVehiclesState.NotRequested) {
            loadVehicles()
        }
    }

    /**
     * Refetch vehicles for the visible map region after the camera settles.
     * An oversized or invalid region withholds markers instead of inventing a box.
     */
    fun onMapViewport(
        minLat: Double,
        minLon: Double,
        maxLat: Double,
        maxLon: Double,
    ) {
        if (mode != NearbyViewMode.MAP) return
        val bbox = ViewportBbox.fromVisibleRegion(minLat, minLon, maxLat, maxLon)
        if (bbox == null) {
            vehiclesJob?.cancel()
            publishVehicles(
                NearbyVehiclesState.Withheld(
                    "Zoom in to load vehicles for this viewport. The API bbox span is capped at 5 degrees.",
                ),
            )
            lastVehicleBbox = null
            lastVisibleBounds = null
            return
        }
        if (bbox == lastVehicleBbox) return
        lastVisibleBounds = VisibleVehicleBounds(minLat, minLon, maxLat, maxLon)
        loadVehicles(bbox)
    }

    /** Fetch vehicles for the current nearby viewport. Does not poll. */
    private fun loadVehicles(bbox: String? = null) {
        val content = _state.value as? NearbyUiState.Content ?: return
        if (vehiclesJob?.isActive == true && bbox == null) return
        if (bbox != null) vehiclesJob?.cancel()
        val queryBbox = bbox ?: ViewportBbox.around(content.pinLat, content.pinLon, content.radiusM)
        lastVehicleBbox = queryBbox
        publishVehicles(NearbyVehiclesState.Loading)
        vehiclesJob =
            viewModelScope.launch {
                val result =
                    vehicleResolver
                        .resolveNearbyVehicles(
                            stopProviderIds = content.stops.map { it.providerId },
                            lat = content.pinLat,
                            lon = content.pinLon,
                            radiusM = content.radiusM,
                            bbox = queryBbox,
                        ).fold(
                        onSuccess = { resolved ->
                            if (RealtimeFeedProbe.isUnloaded(resolved.response)) {
                                NearbyVehiclesState.Withheld(resolved.feed.note)
                            } else {
                                nearbyVehiclesState(
                                    response = resolved.response,
                                    feedLabel = resolved.feed.label,
                                    centerLat = content.pinLat,
                                    centerLon = content.pinLon,
                                    radiusM = content.radiusM,
                                    viewport = if (bbox != null) lastVisibleBounds else null,
                                )
                            }
                        },
                        onFailure = { throwable ->
                            NearbyVehiclesState.Unavailable(offline = throwable.toAppError().isOffline())
                        },
                    )
                publishVehicles(result)
            }
    }

    private fun publishVehicles(next: NearbyVehiclesState) {
        vehicles = next
        _state.update { current ->
            when (current) {
                is NearbyUiState.Content -> current.copy(vehicles = next)
                else -> current
            }
        }
    }

    fun toggleFavourite(
        stopId: String,
        stopName: String,
    ) {
        viewModelScope.launch {
            if (favouritesRepository.isStopFavourite(stopId)) {
                favouritesRepository.removeStop(stopId)
            } else {
                favouritesRepository.addStop(stopId = stopId, name = stopName)
            }
            val favourites = favouritesRepository.listStops().map { it.stopId }.toSet()
            _state.update { ui ->
                when (ui) {
                    is NearbyUiState.Content -> ui.copy(favouriteIds = favourites)
                    else -> ui
                }
            }
        }
    }
}

internal fun Throwable.toAppError(): AppError =
    (this as? RepositoryException)?.error
        ?: AppError.Unknown(message ?: "Unknown failure")
