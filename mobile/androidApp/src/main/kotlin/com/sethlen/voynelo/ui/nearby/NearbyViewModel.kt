package com.sethlen.voynelo.ui.nearby // pragma: allowlist secret

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sethlen.voynelo.data.schedule.DemoPins // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.RepositoryException // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.local.FavouritesRepository // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.AppError // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetNearbyStopsUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.NearbyQuery // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.NearbyStop // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ScheduleDataSource // pragma: allowlist secret
import com.sethlen.voynelo.ui.isOffline // pragma: allowlist secret
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class NearbyViewMode {
    LIST,
    MAP_PLACEHOLDER,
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
        val radiusM: Int,
        val favouriteIds: Set<String>,
        val mode: NearbyViewMode,
        val fromCache: Boolean,
        val stale: Boolean = false, // pragma: allowlist secret
        val offline: Boolean = false, // pragma: allowlist secret
    ) : NearbyUiState
}

class NearbyViewModel(
    private val getNearbyStops: GetNearbyStopsUseCase,
    private val favouritesRepository: FavouritesRepository,
) : ViewModel() {
    private val pin = DemoPins.CollegeGreen
    private val query =
        NearbyQuery(lat = pin.lat, lon = pin.lon, radiusM = 2000, limit = 50)

    private val _state = MutableStateFlow<NearbyUiState>(NearbyUiState.Loading)
    val state: StateFlow<NearbyUiState> = _state.asStateFlow()

    private var mode: NearbyViewMode = NearbyViewMode.LIST

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.value = NearbyUiState.Loading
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
                                pinNote = pin.note,
                                radiusM = fetch.data.radiusM,
                                favouriteIds = favourites,
                                mode = mode,
                                fromCache = fetch.source == ScheduleDataSource.CACHE,
                                stale = fetch.source == ScheduleDataSource.STALE,
                            )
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
        mode =
            when (mode) {
                NearbyViewMode.LIST -> NearbyViewMode.MAP_PLACEHOLDER
                NearbyViewMode.MAP_PLACEHOLDER -> NearbyViewMode.LIST
            }
        _state.update { current ->
            when (current) {
                is NearbyUiState.Content -> current.copy(mode = mode)
                else -> current
            }
        }
    }

    fun toggleFavourite(stopId: String, stopName: String) {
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
