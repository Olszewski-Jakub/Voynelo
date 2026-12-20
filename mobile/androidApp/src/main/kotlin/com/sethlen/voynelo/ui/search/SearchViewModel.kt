package com.sethlen.voynelo.ui.search // pragma: allowlist secret

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sethlen.voynelo.data.schedule.CanonicalId // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.AppError // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.DeparturesQuery // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetStopDeparturesUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ScheduleDataSource // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ScheduledDeparture // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.SearchResponse // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.SearchScheduleFetchUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.SearchScheduleUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.SearchStopHit // pragma: allowlist secret
import com.sethlen.voynelo.ui.isOffline // pragma: allowlist secret
import com.sethlen.voynelo.ui.nearby.toAppError // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetRouteDeparturesFetchUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.SearchRouteHit // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.remainingDepartures // pragma: allowlist secret
import java.time.Clock
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface SearchStopNext {
    data object Loading : SearchStopNext

    data class Ready(
        val next: ScheduledDeparture?,
        val fromCache: Boolean = false, // pragma: allowlist secret
        val scheduleCacheStale: Boolean = false, // pragma: allowlist secret
        val fetchedAtEpochMs: Long = 0L,
        val timeZone: String? = null,
    ) : SearchStopNext

    data object Unavailable : SearchStopNext
}

sealed interface SearchUiState {
    data object Idle : SearchUiState

    data object Loading : SearchUiState

    data class Empty(
        val query: String,
        val fromCache: Boolean = false, // pragma: allowlist secret
        val scheduleCacheStale: Boolean = false, // pragma: allowlist secret
        val fetchedAtEpochMs: Long = 0L,
    ) : SearchUiState

    data class Error(
        val error: AppError,
        val offline: Boolean,
    ) : SearchUiState

    data class Content(
        val result: SearchResponse,
        val loadingMore: Boolean = false, // pragma: allowlist secret
        val fromCache: Boolean = false, // pragma: allowlist secret
        val scheduleCacheStale: Boolean = false, // pragma: allowlist secret
        val fetchedAtEpochMs: Long = 0L,
        val nextDepartures: Map<String, SearchStopNext> = emptyMap(),
        val nextRouteDepartures: Map<String, SearchStopNext> = emptyMap(),
    ) : SearchUiState
}

class SearchViewModel(
    private val searchSchedule: SearchScheduleFetchUseCase,
    private val getStopDepartures: GetStopDeparturesUseCase,
    private val getRouteDepartures: GetRouteDeparturesFetchUseCase,
    private val clock: Clock = Clock.systemUTC(),
) : ViewModel() {
    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _state = MutableStateFlow<SearchUiState>(SearchUiState.Idle)
    val state: StateFlow<SearchUiState> = _state.asStateFlow()

    private var searchJob: Job? = null
    private var departureJob: Job? = null
    private var departureGeneration = 0

    fun onQueryChange(value: String) {
        _query.value = value
        searchJob?.cancel()
        departureJob?.cancel()
        departureGeneration += 1
        if (value.isBlank()) {
            _state.value = SearchUiState.Idle
            return
        }
        searchJob =
            viewModelScope.launch {
                delay(250)
                _state.value = SearchUiState.Loading
                searchSchedule(value.trim()).fold(
                    onSuccess = { fetch ->
                        val response = fetch.data
                        val empty = response.stops.isEmpty() && response.routes.isEmpty()
                        val fromCache = fetch.source == ScheduleDataSource.CACHE
                        val stale = fetch.source == ScheduleDataSource.STALE
                        _state.value =
                            if (empty) {
                                SearchUiState.Empty(
                                    query = response.query,
                                    fromCache = fromCache || stale,
                                    scheduleCacheStale = stale,
                                    fetchedAtEpochMs = fetch.fetchedAtEpochMs,
                                )
                            } else {
                                SearchUiState.Content(
                                    result = response,
                                    fromCache = fromCache || stale,
                                    scheduleCacheStale = stale,
                                    fetchedAtEpochMs = fetch.fetchedAtEpochMs,
                                    nextDepartures = loadingDepartures(response.stops),
                                    nextRouteDepartures = loadingRouteDepartures(response.routes),
                                )
                            }
                        if (!empty) {
                            loadNextDepartures(response.stops, response.routes)
                        }
                    },
                    onFailure = { throwable ->
                        val error = throwable.toAppError()
                        _state.value =
                            SearchUiState.Error(
                                error = error,
                                offline = error.isOffline(),
                            )
                    },
                )
            }
    }

    fun loadMore() {
        val current = _state.value as? SearchUiState.Content ?: return
        if (current.loadingMore) return
        if (!current.result.stopsTruncated && !current.result.routesTruncated) return
        val stopOffset = current.result.stops.size
        val routeOffset = current.result.routes.size
        if (stopOffset > SearchScheduleUseCase.MAX_OFFSET || routeOffset > SearchScheduleUseCase.MAX_OFFSET) {
            return
        }
        val query = _query.value.trim()
        if (query.isBlank()) return
        _state.value = current.copy(loadingMore = true)
        searchJob?.cancel()
        searchJob =
            viewModelScope.launch {
                searchSchedule(
                    query,
                    stopOffset = stopOffset,
                    routeOffset = routeOffset,
                ).fold(
                    onSuccess = { page ->
                        val latest = _state.value as? SearchUiState.Content ?: return@fold
                        if (_query.value.trim() != query) return@fold
                        val stops =
                            if (latest.result.stopsTruncated) {
                                (latest.result.stops + page.data.stops).distinctBy { it.id }
                            } else {
                                latest.result.stops
                            }
                        val routes =
                            if (latest.result.routesTruncated) {
                                (latest.result.routes + page.data.routes).distinctBy { it.id }
                            } else {
                                latest.result.routes
                            }
                        val nextDepartures = latest.nextDepartures.toMutableMap()
                        for (stop in stops.take(MAX_SEARCH_NEXT_DEPARTURES)) {
                            if (stop.id !in nextDepartures) {
                                nextDepartures[stop.id] = SearchStopNext.Loading
                            }
                        }
                        val nextRouteDepartures = latest.nextRouteDepartures.toMutableMap()
                        for (route in routes.take(MAX_SEARCH_NEXT_DEPARTURES)) {
                            if (route.id !in nextRouteDepartures) {
                                nextRouteDepartures[route.id] = SearchStopNext.Loading
                            }
                        }
                        _state.value =
                            SearchUiState.Content(
                                result =
                                    latest.result.copy(
                                        stops = stops,
                                        routes = routes,
                                        stopsTruncated = latest.result.stopsTruncated && page.data.stopsTruncated,
                                        routesTruncated = latest.result.routesTruncated && page.data.routesTruncated,
                                    ),
                                fromCache = latest.fromCache || page.source != ScheduleDataSource.NETWORK,
                                scheduleCacheStale =
                                    latest.scheduleCacheStale || page.source == ScheduleDataSource.STALE,
                                fetchedAtEpochMs =
                                    if (latest.fetchedAtEpochMs > 0L) {
                                        latest.fetchedAtEpochMs
                                    } else {
                                        page.fetchedAtEpochMs
                                    },
                                nextDepartures = nextDepartures,
                                nextRouteDepartures = nextRouteDepartures,
                            )
                        loadNextDepartures(stops, routes)
                    },
                    onFailure = {
                        val latest = _state.value as? SearchUiState.Content ?: return@fold
                        _state.value = latest.copy(loadingMore = false) // pragma: allowlist secret
                    },
                )
            }
    }

    private fun loadingDepartures(stops: List<SearchStopHit>): Map<String, SearchStopNext> =
        stops.take(MAX_SEARCH_NEXT_DEPARTURES).associate { it.id to SearchStopNext.Loading }

    private fun loadingRouteDepartures(routes: List<SearchRouteHit>): Map<String, SearchStopNext> =
        routes.take(MAX_SEARCH_NEXT_DEPARTURES).associate { it.id to SearchStopNext.Loading }

    private fun loadNextDepartures(
        stops: List<SearchStopHit>,
        routes: List<SearchRouteHit>,
    ) {
        departureJob?.cancel()
        val generation = departureGeneration
        val boundedStops = stops.take(MAX_SEARCH_NEXT_DEPARTURES)
        val boundedRoutes = routes.take(MAX_SEARCH_NEXT_DEPARTURES)
        departureJob =
            viewModelScope.launch {
                for (stop in boundedStops) {
                    if (generation != departureGeneration) return@launch
                    val current = _state.value as? SearchUiState.Content ?: return@launch
                    if (current.nextDepartures[stop.id] is SearchStopNext.Ready ||
                        current.nextDepartures[stop.id] is SearchStopNext.Unavailable
                    ) {
                        continue
                    }
                    val loaded = loadStopNext(stop.id)
                    if (generation != departureGeneration) return@launch
                    val latest = _state.value as? SearchUiState.Content ?: return@launch
                    _state.value = latest.copy(nextDepartures = latest.nextDepartures + (stop.id to loaded))
                }
                for (route in boundedRoutes) {
                    if (generation != departureGeneration) return@launch
                    val current = _state.value as? SearchUiState.Content ?: return@launch
                    if (current.nextRouteDepartures[route.id] is SearchStopNext.Ready ||
                        current.nextRouteDepartures[route.id] is SearchStopNext.Unavailable
                    ) {
                        continue
                    }
                    val loaded = loadRouteNext(route.id)
                    if (generation != departureGeneration) return@launch
                    val latest = _state.value as? SearchUiState.Content ?: return@launch
                    _state.value = latest.copy(nextRouteDepartures = latest.nextRouteDepartures + (route.id to loaded))
                }
            }
    }

    private suspend fun loadStopNext(stopId: String): SearchStopNext {
        val id = CanonicalId.parse(stopId) ?: return SearchStopNext.Unavailable
        val fetch =
            getStopDepartures(
                DeparturesQuery(
                    providerId = id.providerId,
                    feedId = id.feedId,
                    externalId = id.externalId,
                ),
            ).getOrElse { return SearchStopNext.Unavailable }
        return SearchStopNext.Ready(
            next = fetch.data.departures.firstOrNull(),
            fromCache = fetch.source == ScheduleDataSource.CACHE || fetch.source == ScheduleDataSource.STALE,
            scheduleCacheStale = fetch.source == ScheduleDataSource.STALE,
            fetchedAtEpochMs = fetch.fetchedAtEpochMs,
            timeZone = fetch.data.timeZone,
        )
    }

    private suspend fun loadRouteNext(routeId: String): SearchStopNext {
        val id = CanonicalId.parse(routeId) ?: return SearchStopNext.Unavailable
        val fetch =
            getRouteDepartures(
                id.providerId,
                id.feedId,
                id.externalId,
            ).getOrElse { return SearchStopNext.Unavailable }
        val zone =
            runCatching { ZoneId.of(fetch.data.timeZone) }
                .getOrDefault(ZoneOffset.UTC)
        val localNow = clock.instant().atZone(zone)
        val remaining =
            remainingDepartures(
                departures = fetch.data.departures,
                boardServiceDate = fetch.data.serviceDate,
                currentServiceDate = localNow.toLocalDate().toString(),
                afterSeconds = localNow.toLocalTime().toSecondOfDay(),
            )
        return SearchStopNext.Ready(
            next = remaining.firstOrNull(),
            fromCache = fetch.source == ScheduleDataSource.CACHE || fetch.source == ScheduleDataSource.STALE,
            scheduleCacheStale = fetch.source == ScheduleDataSource.STALE,
            fetchedAtEpochMs = fetch.fetchedAtEpochMs,
            timeZone = fetch.data.timeZone,
        )
    }

    companion object {
        const val MAX_SEARCH_NEXT_DEPARTURES = 20
    }
}
