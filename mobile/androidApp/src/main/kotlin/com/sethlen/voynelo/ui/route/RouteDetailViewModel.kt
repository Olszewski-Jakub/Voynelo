package com.sethlen.voynelo.ui.route // pragma: allowlist secret

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sethlen.voynelo.data.schedule.CanonicalId // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.AppError // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetRouteDeparturesFetchUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetRouteDetailFetchUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.RouteDeparturesResponse // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.RouteDetail // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ScheduleDataSource // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ScheduleFetch // pragma: allowlist secret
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

sealed interface RouteDetailUiState {
    data object Loading : RouteDetailUiState

    data class Error(
        val error: AppError,
        val offline: Boolean,
    ) : RouteDetailUiState

    data class Content(
        val route: RouteDetail,
        val timetable: RouteDeparturesResponse? = null,
        val loadingMoreDirections: Boolean = false, // pragma: allowlist secret
        val loadingShapeTripId: String? = null,
        val loadingStopsTripId: String? = null,
        val routeFromCache: Boolean = false, // pragma: allowlist secret
        val routeCacheStale: Boolean = false, // pragma: allowlist secret
        val routeFetchedAtEpochMs: Long = 0L,
        val timetableFromCache: Boolean = false, // pragma: allowlist secret
        val timetableCacheStale: Boolean = false, // pragma: allowlist secret
        val timetableFetchedAtEpochMs: Long = 0L,
        val timetableRemainingOnly: Boolean = false, // pragma: allowlist secret
    ) : RouteDetailUiState
}

class RouteDetailViewModel(
    private val getRouteDetail: GetRouteDetailFetchUseCase,
    private val getRouteDepartures: GetRouteDeparturesFetchUseCase,
    private val routeIdRaw: String,
    private val initialServiceDate: String? = null,
    private val clock: Clock = Clock.systemUTC(),
) : ViewModel() {
    private val routeId = CanonicalId.parse(routeIdRaw)

    private val _state = MutableStateFlow<RouteDetailUiState>(RouteDetailUiState.Loading)
    val state: StateFlow<RouteDetailUiState> = _state.asStateFlow()

    private val _routeDate = MutableStateFlow("")
    val routeDate: StateFlow<String> = _routeDate.asStateFlow()

    private val _dateError = MutableStateFlow<String?>(null)
    val dateError: StateFlow<String?> = _dateError.asStateFlow()

    init {
        publishedInitialServiceDate(initialServiceDate)?.let { _routeDate.value = it }
        refresh()
    }

    fun setRouteDate(date: String) {
        _routeDate.value = date
        _dateError.value = null
    }

    fun showCurrentDate() {
        _routeDate.value = ""
        _dateError.value = null
        refresh()
    }

    fun showRouteDate() {
        val raw = _routeDate.value.trim()
        if (raw.isEmpty()) {
            showCurrentDate()
            return
        }
        val parsed = runCatching { java.time.LocalDate.parse(raw) }.getOrNull()
        if (parsed == null) {
            _dateError.value = "Enter a date as YYYY-MM-DD."
            return
        }
        _routeDate.value = parsed.toString()
        _dateError.value = null
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            if (routeId == null) {
                _state.value =
                    RouteDetailUiState.Error(
                        error = AppError.Unknown("Invalid route id: $routeIdRaw"),
                        offline = false, // pragma: allowlist secret
                    )
                return@launch
            }
            val requestedDate = _routeDate.value.trim().ifEmpty { null }
            if (requestedDate != null && runCatching { java.time.LocalDate.parse(requestedDate) }.isFailure) {
                _dateError.value = "Enter a date as YYYY-MM-DD."
                return@launch
            }
            _state.value = RouteDetailUiState.Loading
            getRouteDetail(routeId.providerId, routeId.feedId, routeId.externalId, requestedDate).fold(
                onSuccess = { fetch ->
                    val timetable =
                        getRouteDepartures(
                            routeId.providerId,
                            routeId.feedId,
                            routeId.externalId,
                            requestedDate ?: fetch.data.serviceDate,
                        ).getOrNull()
                    val remainingOnly = requestedDate == null
                    val shownTimetable = timetable?.data?.let { board ->
                        if (!remainingOnly) {
                            board
                        } else {
                            val zone =
                                runCatching { ZoneId.of(board.timeZone) }
                                    .getOrDefault(ZoneOffset.UTC)
                            val localNow = clock.instant().atZone(zone)
                            board.copy(
                                departures =
                                    remainingDepartures(
                                        departures = board.departures,
                                        boardServiceDate = board.serviceDate,
                                        currentServiceDate = localNow.toLocalDate().toString(),
                                        afterSeconds = localNow.toLocalTime().toSecondOfDay(),
                                    ),
                            )
                        }
                    }
                    _state.value =
                        RouteDetailUiState.Content(
                            route = fetch.data,
                            timetable = shownTimetable,
                            routeFromCache = fetch.source == ScheduleDataSource.CACHE,
                            routeCacheStale = fetch.source == ScheduleDataSource.STALE,
                            routeFetchedAtEpochMs = fetch.fetchedAtEpochMs,
                            timetableFromCache = timetable?.source == ScheduleDataSource.CACHE,
                            timetableCacheStale = timetable?.source == ScheduleDataSource.STALE,
                            timetableFetchedAtEpochMs = timetable?.fetchedAtEpochMs ?: 0L,
                            timetableRemainingOnly = remainingOnly && shownTimetable != null,
                        )
                },
                onFailure = { throwable ->
                    val error = throwable.toAppError()
                    _state.value =
                        RouteDetailUiState.Error(
                            error = error,
                            offline = error.isOffline(),
                        )
                },
            )
        }
    }

    fun loadMoreDirections() {
        val content = _state.value as? RouteDetailUiState.Content ?: return
        val id = routeId ?: return
        if (!content.route.directionsTruncated || content.loadingMoreDirections) return
        if (content.route.directions.size >= 10_000) return
        _state.value = content.copy(loadingMoreDirections = true)
        val requestedDate = _routeDate.value.trim().ifEmpty { null }
        viewModelScope.launch {
            getRouteDetail(
                id.providerId,
                id.feedId,
                id.externalId,
                requestedDate,
                content.route.directions.size,
            ).fold(
                onSuccess = { page ->
                    val latest = _state.value as? RouteDetailUiState.Content ?: return@fold
                    val seen = latest.route.directions.map { it.tripId }.toSet()
                    val merged = latest.route.directions + page.data.directions.filter { it.tripId !in seen }
                    _state.value =
                        latest.withRoutePage(page).copy(
                            route =
                                latest.route.copy(
                                    directions = merged,
                                    directionsTruncated = page.data.directionsTruncated && merged.size < 10_000,
                                ),
                            loadingMoreDirections = false, // pragma: allowlist secret
                        )
                },
                onFailure = {
                    val latest = _state.value as? RouteDetailUiState.Content ?: return@fold
                    _state.value = latest.copy(loadingMoreDirections = false) // pragma: allowlist secret
                },
            )
        }
    }

    fun loadMoreShape(tripId: String) {
        val content = _state.value as? RouteDetailUiState.Content ?: return
        val id = routeId ?: return
        val index = content.route.directions.indexOfFirst { it.tripId == tripId }
        if (index < 0) return
        val direction = content.route.directions[index]
        if (!direction.shapeTruncated || content.loadingShapeTripId != null) return
        if (direction.shape.size >= 10_000) return
        _state.value = content.copy(loadingShapeTripId = tripId)
        val requestedDate = _routeDate.value.trim().ifEmpty { null }
        viewModelScope.launch {
            getRouteDetail(
                id.providerId,
                id.feedId,
                id.externalId,
                requestedDate,
                index,
                direction.shape.size,
            ).fold(
                onSuccess = { page ->
                    val latest = _state.value as? RouteDetailUiState.Content ?: return@fold
                    val incoming = page.data.directions.firstOrNull { it.tripId == tripId }
                    val updated =
                        latest.route.directions.map { current ->
                            if (current.tripId != tripId || incoming == null) {
                                current
                            } else {
                                val seen = current.shape.map { it.sequence }.toSet()
                                val shape = current.shape + incoming.shape.filter { it.sequence !in seen }
                                current.copy(
                                    shape = shape,
                                    shapeTruncated = incoming.shapeTruncated && shape.size < 10_000,
                                )
                            }
                        }
                    _state.value =
                        latest.withRoutePage(page).copy(
                            route = latest.route.copy(directions = updated),
                            loadingShapeTripId = null,
                        )
                },
                onFailure = {
                    val latest = _state.value as? RouteDetailUiState.Content ?: return@fold
                    _state.value = latest.copy(loadingShapeTripId = null)
                },
            )
        }
    }

    fun loadMoreStops(tripId: String) {
        val content = _state.value as? RouteDetailUiState.Content ?: return
        val id = routeId ?: return
        val index = content.route.directions.indexOfFirst { it.tripId == tripId }
        if (index < 0) return
        val direction = content.route.directions[index]
        if (!direction.stopsTruncated || content.loadingStopsTripId != null) return
        if (direction.stops.size >= 10_000) return
        _state.value = content.copy(loadingStopsTripId = tripId)
        val requestedDate = _routeDate.value.trim().ifEmpty { null }
        viewModelScope.launch {
            getRouteDetail(
                id.providerId,
                id.feedId,
                id.externalId,
                requestedDate,
                index,
                0,
                direction.stops.size,
            ).fold(
                onSuccess = { page ->
                    val latest = _state.value as? RouteDetailUiState.Content ?: return@fold
                    val incoming = page.data.directions.firstOrNull { it.tripId == tripId }
                    val updated =
                        latest.route.directions.map { current ->
                            if (current.tripId != tripId || incoming == null) {
                                current
                            } else {
                                val seen = current.stops.map { it.stopSequence }.toSet()
                                val stops = current.stops + incoming.stops.filter { it.stopSequence !in seen }
                                current.copy(
                                    stops = stops,
                                    stopsTruncated = incoming.stopsTruncated && stops.size < 10_000,
                                )
                            }
                        }
                    _state.value =
                        latest.withRoutePage(page).copy(
                            route = latest.route.copy(directions = updated),
                            loadingStopsTripId = null,
                        )
                },
                onFailure = {
                    val latest = _state.value as? RouteDetailUiState.Content ?: return@fold
                    _state.value = latest.copy(loadingStopsTripId = null)
                },
            )
        }
    }
}

private fun RouteDetailUiState.Content.withRoutePage(page: ScheduleFetch<RouteDetail>): RouteDetailUiState.Content {
    val cached = page.source == ScheduleDataSource.CACHE || page.source == ScheduleDataSource.STALE
    if (!cached) return this
    return copy(
        routeFromCache = routeFromCache || page.source == ScheduleDataSource.CACHE,
        routeCacheStale = routeCacheStale || page.source == ScheduleDataSource.STALE,
        routeFetchedAtEpochMs = if (routeFetchedAtEpochMs > 0L) routeFetchedAtEpochMs else page.fetchedAtEpochMs,
    )
}

private fun publishedInitialServiceDate(raw: String?): String? {
    val trimmed = raw?.trim().orEmpty()
    if (trimmed.isEmpty()) return null
    return runCatching { java.time.LocalDate.parse(trimmed).toString() }.getOrNull()
}
