package com.sethlen.voynelo.ui.favourites // pragma: allowlist secret

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sethlen.voynelo.shared.data.local.FavouritesRepository // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.FavouriteDestination // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.FavouriteRoute // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.FavouriteStop // pragma: allowlist secret
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

sealed interface FavouritesUiState {
    data object Loading : FavouritesUiState

    data class Empty(
        val message: String = "Star a stop, route, or destination. Favourites stay on this device only.",
    ) : FavouritesUiState

    data class Error(
        val message: String,
    ) : FavouritesUiState

    data class Content(
        val stops: List<FavouriteStop>,
        val routes: List<FavouriteRoute>,
        val destinations: List<FavouriteDestination>,
    ) : FavouritesUiState
}

class FavouritesViewModel(
    private val favouritesRepository: FavouritesRepository,
) : ViewModel() {
    private val _state = MutableStateFlow<FavouritesUiState>(FavouritesUiState.Loading)
    val state: StateFlow<FavouritesUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                favouritesRepository.observeStops(),
                favouritesRepository.observeRoutes(),
                favouritesRepository.observeDestinations(),
            ) { stops, routes, destinations ->
                if (stops.isEmpty() && routes.isEmpty() && destinations.isEmpty()) {
                    FavouritesUiState.Empty()
                } else {
                    FavouritesUiState.Content(
                        stops = stops,
                        routes = routes,
                        destinations = destinations,
                    )
                }
            }.catch { throwable ->
                emit(
                    FavouritesUiState.Error(
                        message = throwable.message ?: "Could not load favourites",
                    ),
                )
            }.collect { ui ->
                _state.value = ui
            }
        }
    }

    fun removeStop(stopId: String) {
        viewModelScope.launch {
            runCatching { favouritesRepository.removeStop(stopId) }
                .onFailure { throwable ->
                    _state.value =
                        FavouritesUiState.Error(
                            message = throwable.message ?: "Could not remove stop",
                        )
                }
        }
    }

    fun removeRoute(routeId: String) {
        viewModelScope.launch {
            runCatching { favouritesRepository.removeRoute(routeId) }
                .onFailure { throwable ->
                    _state.value =
                        FavouritesUiState.Error(
                            message = throwable.message ?: "Could not remove route",
                        )
                }
        }
    }

    fun moveStop(
        stopId: String,
        delta: Int,
    ) {
        viewModelScope.launch {
            runCatching {
                val stops = favouritesRepository.listStops()
                val ids = stops.map { it.stopId }.toMutableList()
                val index = ids.indexOf(stopId)
                val target = index + delta
                if (index < 0 || target !in ids.indices) return@runCatching
                ids[index] = ids[target].also { ids[target] = ids[index] }
                favouritesRepository.reorderStops(ids)
            }.onFailure { throwable ->
                _state.value =
                    FavouritesUiState.Error(
                        message = throwable.message ?: "Could not reorder stops",
                    )
            }
        }
    }

    fun removeDestination(destinationId: String) {
        viewModelScope.launch {
            runCatching { favouritesRepository.removeDestination(destinationId) }
                .onFailure { throwable ->
                    _state.value =
                        FavouritesUiState.Error(
                            message = throwable.message ?: "Could not remove destination",
                        )
                }
        }
    }

    fun moveDestination(
        destinationId: String,
        delta: Int,
    ) {
        viewModelScope.launch {
            runCatching {
                val destinations = favouritesRepository.listDestinations()
                val ids = destinations.map { it.destinationId }.toMutableList()
                val index = ids.indexOf(destinationId)
                val target = index + delta
                if (index < 0 || target !in ids.indices) return@runCatching
                ids[index] = ids[target].also { ids[target] = ids[index] }
                favouritesRepository.reorderDestinations(ids)
            }.onFailure { throwable ->
                _state.value =
                    FavouritesUiState.Error(
                        message = throwable.message ?: "Could not reorder destinations",
                    )
            }
        }
    }

    fun moveRoute(
        routeId: String,
        delta: Int,
    ) {
        viewModelScope.launch {
            runCatching {
                val routes = favouritesRepository.listRoutes()
                val ids = routes.map { it.routeId }.toMutableList()
                val index = ids.indexOf(routeId)
                val target = index + delta
                if (index < 0 || target !in ids.indices) return@runCatching
                ids[index] = ids[target].also { ids[target] = ids[index] }
                favouritesRepository.reorderRoutes(ids)
            }.onFailure { throwable ->
                _state.value =
                    FavouritesUiState.Error(
                        message = throwable.message ?: "Could not reorder routes",
                    )
            }
        }
    }
}
