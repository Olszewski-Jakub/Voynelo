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
import com.sethlen.voynelo.shared.domain.GetRouteDeparturesFetchUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetStopDeparturesUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetStopDetailFetchUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.favouriteRouteBoard // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.favouriteStopBoard // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedStopCoordinate // pragma: allowlist secret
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
        val routeBoards: Map<String, FavouriteStopBoard> = emptyMap(),
        val destinationBoards: Map<String, FavouriteStopBoard> = emptyMap(),
        val stopCoordinates: Map<String, Pair<Double, Double>> = emptyMap(),
    ) : FavouritesUiState
}

class FavouritesViewModel(
    private val favouritesRepository: FavouritesRepository,
    private val getStopDepartures: GetStopDeparturesUseCase,
    private val getRouteDepartures: GetRouteDeparturesFetchUseCase,
    private val getStopDetail: GetStopDetailFetchUseCase,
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
                        val previous = _state.value as? FavouritesUiState.Content
                        val loadingStops =
                            ui.stops.associate { stop ->
                                stop.stopId to (previous?.stopBoards?.get(stop.stopId) ?: FavouriteStopBoard(loading = true))
                            }
                        val loadingRoutes =
                            ui.routes.associate { route ->
                                route.routeId to (previous?.routeBoards?.get(route.routeId) ?: FavouriteStopBoard(loading = true))
                            }
                        val loadingDestinations =
                            ui.destinations.mapNotNull { destination ->
                                val stopId = destination.stopId?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                                destination.destinationId to (
                                    previous?.destinationBoards?.get(destination.destinationId)
                                        ?: FavouriteStopBoard(loading = true)
                                )
                            }.toMap()
                        _state.value =
                            ui.copy(
                                stopBoards = loadingStops,
                                routeBoards = loadingRoutes,
                                destinationBoards = loadingDestinations,
                                stopCoordinates = previous?.stopCoordinates.orEmpty(),
                            )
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
                val coordinates = current.stopCoordinates.toMutableMap()
                for (stop in current.stops) {
                    boards[stop.stopId] = loadBoard(stop.stopId)
                    val coordinate = loadStopCoordinate(stop.stopId)
                    if (coordinate == null) {
                        coordinates.remove(stop.stopId)
                    } else {
                        coordinates[stop.stopId] = coordinate
                    }
                    if (generation != boardGeneration) return@launch
                    val latest = _state.value as? FavouritesUiState.Content ?: return@launch
                    _state.value = latest.copy(stopBoards = boards.toMap(), stopCoordinates = coordinates.toMap())
                }
                val routeBoards = current.routeBoards.toMutableMap()
                for (route in current.routes) {
                    routeBoards[route.routeId] = loadRouteBoard(route)
                    if (generation != boardGeneration) return@launch
                    val latest = _state.value as? FavouritesUiState.Content ?: return@launch
                    _state.value = latest.copy(routeBoards = routeBoards.toMap())
                }
                val destinationBoards = current.destinationBoards.toMutableMap()
                for (destination in current.destinations) {
                    val stopId = destination.stopId?.takeIf { it.isNotBlank() } ?: continue
                    destinationBoards[destination.destinationId] = loadBoard(stopId)
                    if (generation != boardGeneration) return@launch
                    val latest = _state.value as? FavouritesUiState.Content ?: return@launch
                    _state.value = latest.copy(destinationBoards = destinationBoards.toMap())
                }
            }
    }

    private suspend fun loadStopCoordinate(stopId: String): Pair<Double, Double>? {
        val id = CanonicalId.parse(stopId) ?: return null
        val stop = getStopDetail(id.providerId, id.feedId, id.externalId).getOrNull()?.data ?: return null
        return publishedStopCoordinate(stop.lat, stop.lon)
    }

    private suspend fun loadBoard(stopId: String): FavouriteStopBoard {
        val id = CanonicalId.parse(stopId) ?: return FavouriteStopBoard(unavailable = true)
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

    private suspend fun loadRouteBoard(route: FavouriteRoute): FavouriteStopBoard {
        val id = CanonicalId.parse(route.routeId) ?: return FavouriteStopBoard(unavailable = true)
        val fetch =
            getRouteDepartures(
                id.providerId,
                id.feedId,
                id.externalId,
            ).getOrElse { return FavouriteStopBoard(unavailable = true) }
        val zone =
            runCatching { ZoneId.of(fetch.data.timeZone) }
                .getOrDefault(ZoneOffset.UTC)
        val localNow = clock.instant().atZone(zone)
        return favouriteRouteBoard(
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
