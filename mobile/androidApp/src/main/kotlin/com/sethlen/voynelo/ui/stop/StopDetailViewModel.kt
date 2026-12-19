package com.sethlen.voynelo.ui.stop // pragma: allowlist secret

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sethlen.voynelo.data.schedule.CanonicalId // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.local.FavouritesRepository // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.AppError // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.DeparturesQuery // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetStopDeparturesUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetStopDetailFetchUseCase // pragma: allowlist secret
import com.sethlen.voynelo.ui.search.SearchStopNext // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ScheduleDataSource // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ScheduleFetch // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.StopDetail // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ScheduledDeparture // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedStopCoordinate // pragma: allowlist secret
import com.sethlen.voynelo.ui.isOffline // pragma: allowlist secret
import com.sethlen.voynelo.ui.nearby.toAppError // pragma: allowlist secret
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import com.sethlen.voynelo.shared.domain.remainingDepartures // pragma: allowlist secret
import java.time.Clock
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.launch
import com.sethlen.voynelo.ui.departures.publishedInitialServiceDate // pragma: allowlist secret

sealed interface StopDetailUiState {
    data object Loading : StopDetailUiState

    data class Error(
        val error: AppError,
        val offline: Boolean,
    ) : StopDetailUiState

    data class Content(
        val stop: StopDetail,
        val destinationFavourite: Boolean,
        val loadingMoreRoutes: Boolean = false, // pragma: allowlist secret
        val fromCache: Boolean = false, // pragma: allowlist secret
        val scheduleCacheStale: Boolean = false, // pragma: allowlist secret
        val fetchedAtEpochMs: Long = 0L,
        val nextDeparture: SearchStopNext = SearchStopNext.Loading,
        val departureServiceDate: String? = null,
        val boardDepartures: List<ScheduledDeparture> = emptyList(),
        val boardComplete: Boolean = true, // pragma: allowlist secret
    ) : StopDetailUiState
}

class StopDetailViewModel(
    private val getStopDetail: GetStopDetailFetchUseCase,
    private val favouritesRepository: FavouritesRepository,
    private val stopIdRaw: String,
    private val getStopDepartures: GetStopDeparturesUseCase,
    initialServiceDate: String? = null,
    private val clock: Clock = Clock.systemUTC(),
) : ViewModel() {
    private val boardServiceDate = publishedInitialServiceDate(initialServiceDate)
    private var openedDateIsCurrent = false // pragma: allowlist secret
    private val stopId = CanonicalId.parse(stopIdRaw)

    private val _state = MutableStateFlow<StopDetailUiState>(StopDetailUiState.Loading)
    val state: StateFlow<StopDetailUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            if (stopId == null) {
                _state.value =
                    StopDetailUiState.Error(
                        error = AppError.Unknown("Invalid stop id: $stopIdRaw"),
                        offline = false, // pragma: allowlist secret
                    )
                return@launch
            }
            _state.value = StopDetailUiState.Loading
            getStopDetail(stopId.providerId, stopId.feedId, stopId.externalId).fold(
                onSuccess = { fetch ->
                    _state.value =
                        StopDetailUiState.Content(
                            stop = fetch.data,
                            destinationFavourite = favouritesRepository.isDestinationFavourite(fetch.data.id),
                            fromCache = fetch.source == ScheduleDataSource.CACHE,
                            scheduleCacheStale = fetch.source == ScheduleDataSource.STALE,
                            fetchedAtEpochMs = fetch.fetchedAtEpochMs,
                            nextDeparture = SearchStopNext.Loading,
                            departureServiceDate = boardServiceDate,
                        )
                    loadNextDeparture()
                },
                onFailure = { throwable ->
                    val error = throwable.toAppError()
                    _state.value =
                        StopDetailUiState.Error(
                            error = error,
                            offline = error.isOffline(),
                        )
                },
            )
        }
    }

    fun loadMoreRoutes() {
        val content = _state.value as? StopDetailUiState.Content ?: return
        val id = stopId ?: return
        if (!content.stop.routesTruncated || content.loadingMoreRoutes) return
        if (content.stop.routes.size >= 10_000) return
        _state.value = content.copy(loadingMoreRoutes = true)
        viewModelScope.launch {
            getStopDetail(id.providerId, id.feedId, id.externalId, content.stop.routes.size).fold(
                onSuccess = { page ->
                    val latest = _state.value as? StopDetailUiState.Content ?: return@fold
                    val seen = latest.stop.routes.map { it.id }.toSet()
                    val merged = latest.stop.routes + page.data.routes.filter { it.id !in seen }
                    _state.value =
                        latest.withStopPage(page).copy(
                            stop =
                                latest.stop.copy(
                                    routes = merged,
                                    routesTruncated = page.data.routesTruncated && merged.size < 10_000,
                                ),
                            loadingMoreRoutes = false, // pragma: allowlist secret
                        )
                },
                onFailure = {
                    val latest = _state.value as? StopDetailUiState.Content ?: return@fold
                    _state.value = latest.copy(loadingMoreRoutes = false) // pragma: allowlist secret
                },
            )
        }
    }

    private fun loadNextDeparture() {
        val id = stopId ?: return
        viewModelScope.launch {
            var boardRows = emptyList<ScheduledDeparture>()
            var boardComplete = true
            val loaded =
                getStopDepartures(
                    DeparturesQuery(
                        providerId = id.providerId,
                        feedId = id.feedId,
                        externalId = id.externalId,
                        serviceDate = boardServiceDate,
                    ),
                ).fold(
                    onSuccess = { fetch ->
                        val zone =
                            runCatching { ZoneId.of(fetch.data.timeZone) }
                                .getOrDefault(ZoneOffset.UTC)
                        val localNow = clock.instant().atZone(zone)
                        val currentDate = localNow.toLocalDate().toString()
                        val openedToday = boardServiceDate != null && fetch.data.serviceDate == currentDate
                        val rows =
                            if (openedToday) {
                                remainingDepartures(
                                    departures = fetch.data.departures,
                                    boardServiceDate = fetch.data.serviceDate,
                                    currentServiceDate = currentDate,
                                    afterSeconds = localNow.toLocalTime().toSecondOfDay(),
                                )
                            } else {
                                fetch.data.departures
                            }
                        if (openedToday) {
                            openedDateIsCurrent = true
                        }
                        boardRows = rows
                        boardComplete = fetch.data.departures.size < DeparturesQuery.DEFAULT_LIMIT
                        SearchStopNext.Ready(
                            next = rows.firstOrNull(),
                            fromCache = fetch.source == ScheduleDataSource.CACHE || fetch.source == ScheduleDataSource.STALE,
                            scheduleCacheStale = fetch.source == ScheduleDataSource.STALE,
                            fetchedAtEpochMs = fetch.fetchedAtEpochMs,
                            timeZone = fetch.data.timeZone,
                        )
                    },
                    onFailure = { SearchStopNext.Unavailable },
                )
            val latest = _state.value as? StopDetailUiState.Content ?: return@launch
            if (latest.stop.id != stopIdRaw && latest.stop.id != id.path) return@launch
            _state.value =
                latest.copy(
                    nextDeparture = loaded,
                    departureServiceDate = if (openedDateIsCurrent) null else latest.departureServiceDate,
                    boardDepartures = boardRows,
                    boardComplete = boardComplete,
                )
        }
    }

    fun toggleDestination() {
        val content = _state.value as? StopDetailUiState.Content ?: return
        val stop = content.stop
        val coordinate = publishedStopCoordinate(stop.lat, stop.lon) ?: return
        val lat = coordinate.first
        val lon = coordinate.second
        viewModelScope.launch {
            if (favouritesRepository.isDestinationFavourite(stop.id)) {
                favouritesRepository.removeDestination(stop.id)
            } else {
                favouritesRepository.addDestination(
                    destinationId = stop.id,
                    name = stop.name,
                    stopId = stop.id,
                    lat = lat,
                    lon = lon,
                )
            }
            val latest = _state.value as? StopDetailUiState.Content ?: return@launch
            _state.value =
                latest.copy(
                    destinationFavourite = favouritesRepository.isDestinationFavourite(stop.id),
                )
        }
    }
}

private fun StopDetailUiState.Content.withStopPage(page: ScheduleFetch<StopDetail>): StopDetailUiState.Content {
    val cached = page.source == ScheduleDataSource.CACHE || page.source == ScheduleDataSource.STALE
    if (!cached) return this
    return copy(
        fromCache = fromCache || page.source == ScheduleDataSource.CACHE,
        scheduleCacheStale = scheduleCacheStale || page.source == ScheduleDataSource.STALE,
        fetchedAtEpochMs = if (fetchedAtEpochMs > 0L) fetchedAtEpochMs else page.fetchedAtEpochMs,
    )
}
