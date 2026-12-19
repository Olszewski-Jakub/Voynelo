package com.sethlen.voynelo.ui.favourites // pragma: allowlist secret

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sethlen.voynelo.data.schedule.CanonicalId // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.local.FavouritesRepository // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.DeparturesQuery // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.FavouriteDestination // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.FavouriteRoute // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.FavouriteStop // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.FavouriteStopBoard // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetStopDeparturesUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.favouriteStopBoard // pragma: allowlist secret
import java.time.Clock
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.Job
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
        val stopBoards: Map<String, FavouriteStopBoard> = emptyMap(),
    ) : FavouritesUiState
}

class FavouritesViewModel(
    private val favouritesRepository: FavouritesRepository,
    private val getStopDepartures: GetStopDeparturesUseCase,
    private val clock: Clock = Clock.systemUTC(),
) : ViewModel() {
    private val _state = MutableStateFlow<FavouritesUiState>(FavouritesUiState.Loading)
    val state: StateFlow<FavouritesUiState> = _state.asStateFlow()
    private var boardJob: Job? = null
    private var boardGeneration = 0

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
                when (ui) {
                    is FavouritesUiState.Content -> {
                        val previous = (_state.value as? FavouritesUiState.Content)?.stopBoards.orEmpty()
                        val loading =
                            ui.stops.associate { stop ->
                                stop.stopId to (previous[stop.stopId] ?: FavouriteStopBoard(loading = true))
                            }
                        _state.value = ui.copy(stopBoards = loading)
                        refreshDepartures()
                    }
                    else -> {
                        boardJob?.cancel()
                        _state.value = ui
                    }
                }
            }
        }
    }

    fun refreshDepartures() {
        val current = _state.value as? FavouritesUiState.Content ?: return
        val generation = ++boardGeneration
        boardJob?.cancel()
        boardJob =
            viewModelScope.launch {
                val boards = current.stopBoards.toMutableMap()
                for (stop in current.stops) {
                    boards[stop.stopId] = loadBoard(stop)
                    if (generation != boardGeneration) return@launch
                    val latest = _state.value as? FavouritesUiState.Content ?: return@launch
                    _state.value = latest.copy(stopBoards = boards.toMap())
                }
            }
    }

    private suspend fun loadBoard(stop: FavouriteStop): FavouriteStopBoard {
        val id = CanonicalId.parse(stop.stopId) ?: return FavouriteStopBoard(unavailable = true)
        val fetch =
            getStopDepartures(
                DeparturesQuery(
                    providerId = id.providerId,
                    feedId = id.feedId,
                    externalId = id.externalId,
                ),
            ).getOrElse { return FavouriteStopBoard(unavailable = true) }
        val zone =
            runCatching { ZoneId.of(fetch.data.timeZone) }
                .getOrDefault(ZoneOffset.UTC)
        val localNow = clock.instant().atZone(zone)
        return favouriteStopBoard(
            fetch = fetch,
            currentServiceDate = localNow.toLocalDate().toString(),
            afterSeconds = localNow.toLocalTime().toSecondOfDay(),
        )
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
