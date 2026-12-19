package com.sethlen.voynelo.ui.search // pragma: allowlist secret

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sethlen.voynelo.shared.domain.AppError // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ScheduleDataSource // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.SearchResponse // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.SearchScheduleFetchUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.SearchScheduleUseCase // pragma: allowlist secret
import com.sethlen.voynelo.ui.isOffline // pragma: allowlist secret
import com.sethlen.voynelo.ui.nearby.toAppError // pragma: allowlist secret
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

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
    ) : SearchUiState
}

class SearchViewModel(
    private val searchSchedule: SearchScheduleFetchUseCase,
) : ViewModel() {
    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _state = MutableStateFlow<SearchUiState>(SearchUiState.Idle)
    val state: StateFlow<SearchUiState> = _state.asStateFlow()

    private var searchJob: Job? = null

    fun onQueryChange(value: String) {
        _query.value = value
        searchJob?.cancel()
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
                                )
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
                            )
                    },
                    onFailure = {
                        val latest = _state.value as? SearchUiState.Content ?: return@fold
                        _state.value = latest.copy(loadingMore = false) // pragma: allowlist secret
                    },
                )
            }
    }
}