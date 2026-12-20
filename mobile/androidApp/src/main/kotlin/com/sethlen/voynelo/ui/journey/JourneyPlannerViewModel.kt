package com.sethlen.voynelo.ui.journey // pragma: allowlist secret

import com.sethlen.voynelo.ui.search.SearchStopNext // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetStopDeparturesUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.DeparturesQuery // pragma: allowlist secret
import com.sethlen.voynelo.data.schedule.CanonicalId // pragma: allowlist secret
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sethlen.voynelo.data.DemoRealtimeFeeds // pragma: allowlist secret
import com.sethlen.voynelo.data.schedule.DemoPins // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.RepositoryException // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.local.FavouritesRepository // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.AppError // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetDisruptionsUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.JourneyDisruptionMatch // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.JourneyPlanRequest // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.JourneyPlanResponse // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.PlanJourneyUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.RealtimeFeedProbe // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ScheduleHonesty // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ScheduleDataSource // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.SearchScheduleFetchUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.SearchScheduleUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.SearchStopHit // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedStopCoordinate // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ServiceAlert // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.toServiceAlerts // pragma: allowlist secret
import com.sethlen.voynelo.ui.isOffline // pragma: allowlist secret
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

sealed interface JourneyUiState {
    data object Idle : JourneyUiState

    data object Loading : JourneyUiState

    data class Error(
        val error: AppError,
        val offline: Boolean,
    ) : JourneyUiState

    data class Result(
        val response: JourneyPlanResponse,
    ) : JourneyUiState
}

enum class PlanWhen {
    LEAVE_NOW,
    DEPART_AT,
    ARRIVE_BY,
}

data class PlannerEndpoint(
    val label: String,
    val lat: Double,
    val lon: Double,
    val note: String,
    val stopId: String? = null,
    val providerId: String? = null,
)

sealed interface PlannerDisruptionState {
    data object Idle : PlannerDisruptionState

    data object Loading : PlannerDisruptionState

    data class Unavailable(val message: String) : PlannerDisruptionState

    data class Ready(
        val feedNote: String,
        val freshness: String,
        val matched: List<ServiceAlert>,
        val loadedCount: Int,
    ) : PlannerDisruptionState
}

data class JourneyPlannerForm(
    val fromPin: PlannerEndpoint = DemoPins.CollegeGreen.toEndpoint(),
    val toPin: PlannerEndpoint = DemoPins.Harbour.toEndpoint(),
    val planWhen: PlanWhen = PlanWhen.LEAVE_NOW,
    val date: String = LocalDate.now(DUBLIN).toString(),
    val clock: String = "09:00",
    val dateError: String? = null,
    val clockError: String? = null,
)

sealed interface PlannerSearchState {
    data object Idle : PlannerSearchState

    data object Loading : PlannerSearchState

    data class Empty(
        val query: String,
        val fromCache: Boolean = false, // pragma: allowlist secret
        val scheduleCacheStale: Boolean = false, // pragma: allowlist secret
        val fetchedAtEpochMs: Long = 0L,
        val nextDepartures: Map<String, SearchStopNext> = emptyMap(),
    ) : PlannerSearchState

    data class Error(val message: String) : PlannerSearchState

    data class Results(
        val stops: List<SearchStopHit>,
        val stopsTruncated: Boolean = false, // pragma: allowlist secret
        val fetchedStopCount: Int = stops.size,
        val loadingMore: Boolean = false, // pragma: allowlist secret
        val fromCache: Boolean = false, // pragma: allowlist secret
        val scheduleCacheStale: Boolean = false, // pragma: allowlist secret
        val fetchedAtEpochMs: Long = 0L,
        val nextDepartures: Map<String, SearchStopNext> = emptyMap(),
    ) : PlannerSearchState
}

class JourneyPlannerViewModel(
    private val planJourney: PlanJourneyUseCase,
    private val searchSchedule: SearchScheduleFetchUseCase,
    private val getDisruptions: GetDisruptionsUseCase,
    private val favouritesRepository: FavouritesRepository,
    private val getStopDepartures: GetStopDeparturesUseCase,
) : ViewModel() {
    private val _destinationFavourite = MutableStateFlow(false) // pragma: allowlist secret
    val destinationFavourite: StateFlow<Boolean> = _destinationFavourite.asStateFlow()
    private val _form = MutableStateFlow(JourneyPlannerForm())
    val form: StateFlow<JourneyPlannerForm> = _form.asStateFlow()

    private val _state = MutableStateFlow<JourneyUiState>(JourneyUiState.Idle)
    val state: StateFlow<JourneyUiState> = _state.asStateFlow()

    private val _search = MutableStateFlow<PlannerSearchState>(PlannerSearchState.Idle)
    val search: StateFlow<PlannerSearchState> = _search.asStateFlow()
    private var searchJob: Job? = null
    private var departureJob: Job? = null
    private var departureGeneration = 0
    private var plannerSearchQuery = ""

    private val _disruptions = MutableStateFlow<PlannerDisruptionState>(PlannerDisruptionState.Idle)
    val disruptions: StateFlow<PlannerDisruptionState> = _disruptions.asStateFlow()

    fun refreshDestinationFavourite() {
        viewModelScope.launch {
            val stopId = _form.value.toPin.stopId
            _destinationFavourite.value =
                if (stopId.isNullOrBlank()) {
                    false // pragma: allowlist secret
                } else {
                    favouritesRepository.isDestinationFavourite(stopId)
                }
        }
    }

    fun toggleDestinationFavourite() {
        val pin = _form.value.toPin
        val stopId = pin.stopId ?: return
        val coordinate = publishedStopCoordinate(pin.lat, pin.lon)
        viewModelScope.launch {
            if (favouritesRepository.isDestinationFavourite(stopId)) {
                favouritesRepository.removeDestination(stopId)
            } else {
                val saved = coordinate ?: return@launch
                favouritesRepository.addDestination(
                    destinationId = stopId,
                    name = pin.label,
                    stopId = stopId,
                    lat = saved.first,
                    lon = saved.second,
                )
            }
            _destinationFavourite.value = favouritesRepository.isDestinationFavourite(stopId)
        }
    }

    fun swapEnds() {
        _form.update { current ->
            current.copy(fromPin = current.toPin, toPin = current.fromPin, clockError = null)
        }
        _state.value = JourneyUiState.Idle
        _disruptions.value = PlannerDisruptionState.Idle
    }

    fun setFrom(endpoint: PlannerEndpoint) {
        _form.update { it.copy(fromPin = endpoint, clockError = null) }
        _state.value = JourneyUiState.Idle
        _disruptions.value = PlannerDisruptionState.Idle
    }

    fun setTo(endpoint: PlannerEndpoint) {
        _form.update { it.copy(toPin = endpoint, clockError = null) }
        _state.value = JourneyUiState.Idle
        _disruptions.value = PlannerDisruptionState.Idle
    }

    fun searchStops(query: String) {
        val trimmed = query.trim()
        plannerSearchQuery = trimmed
        searchJob?.cancel()
        departureJob?.cancel()
        departureGeneration += 1
        if (trimmed.length < 2) {
            _search.value = PlannerSearchState.Idle
            return
        }
        searchJob =
            viewModelScope.launch {
                delay(250)
                _search.value = PlannerSearchState.Loading
                searchSchedule(trimmed).fold(
                    onSuccess = { fetch ->
                        val response = fetch.data
                        val stops = response.stops.filter { publishedStopCoordinate(it.lat, it.lon) != null }
                        val fromCache = fetch.source != ScheduleDataSource.NETWORK
                        val stale = fetch.source == ScheduleDataSource.STALE
                        _search.value =
                            if (stops.isEmpty() && !response.stopsTruncated) {
                                PlannerSearchState.Empty(
                                    query = trimmed,
                                    fromCache = fromCache,
                                    scheduleCacheStale = stale,
                                    fetchedAtEpochMs = fetch.fetchedAtEpochMs,
                                )
                            } else {
                                PlannerSearchState.Results(
                                    stops = stops,
                                    stopsTruncated = response.stopsTruncated,
                                    fetchedStopCount = response.stops.size,
                                    fromCache = fromCache,
                                    scheduleCacheStale = stale,
                                    fetchedAtEpochMs = fetch.fetchedAtEpochMs,
                                    nextDepartures = stops.take(MAX_PLANNER_NEXT_DEPARTURES).associate { it.id to SearchStopNext.Loading },
                                )
                            }
                        if (stops.isNotEmpty()) {
                            loadNextDepartures(stops)
                        }
                    },
                    onFailure = { throwable ->
                        val message =
                            (throwable as? RepositoryException)?.error?.let { error ->
                                when (error) {
                                    is AppError.Network -> error.message
                                    is AppError.Offline -> error.message
                                    is AppError.Http -> "HTTP ${error.status}"
                                    is AppError.Serialization -> error.message
                                    is AppError.NotFound -> error.message
                                    is AppError.Unknown -> error.message
                                }
                            } ?: (throwable.message ?: "Search failed")
                        _search.value = PlannerSearchState.Error(message)
                    },
                )
            }
    }

    fun loadMoreStops() {
        val current = _search.value as? PlannerSearchState.Results ?: return
        if (current.loadingMore || !current.stopsTruncated) return
        if (current.fetchedStopCount > SearchScheduleUseCase.MAX_OFFSET) return
        val query = plannerSearchQuery
        if (query.length < 2) return
        _search.value = current.copy(loadingMore = true)
        searchJob?.cancel()
        searchJob =
            viewModelScope.launch {
                searchSchedule(query, stopOffset = current.fetchedStopCount).fold(
                    onSuccess = { fetch ->
                        val latest = _search.value as? PlannerSearchState.Results ?: return@fold
                        if (plannerSearchQuery != query) return@fold
                        val response = fetch.data
                        val merged =
                            (latest.stops + response.stops.filter { publishedStopCoordinate(it.lat, it.lon) != null })
                                .distinctBy { it.id }
                        val nextDepartures = latest.nextDepartures.toMutableMap()
                        for (stop in merged.take(MAX_PLANNER_NEXT_DEPARTURES)) {
                            if (stop.id !in nextDepartures) {
                                nextDepartures[stop.id] = SearchStopNext.Loading
                            }
                        }
                        _search.value =
                            PlannerSearchState.Results(
                                stops = merged,
                                stopsTruncated = response.stopsTruncated,
                                fetchedStopCount = latest.fetchedStopCount + response.stops.size,
                                fromCache = latest.fromCache || fetch.source != ScheduleDataSource.NETWORK,
                                scheduleCacheStale =
                                    latest.scheduleCacheStale || fetch.source == ScheduleDataSource.STALE,
                                fetchedAtEpochMs =
                                    if (latest.fetchedAtEpochMs > 0L) {
                                        latest.fetchedAtEpochMs
                                    } else {
                                        fetch.fetchedAtEpochMs
                                    },
                                nextDepartures = nextDepartures,
                            )
                        loadNextDepartures(merged)
                    },
                    onFailure = {
                        val latest = _search.value as? PlannerSearchState.Results ?: return@fold
                        _search.value = latest.copy(loadingMore = false) // pragma: allowlist secret
                    },
                )
            }
    }

    fun setPlanWhen(planWhen: PlanWhen) {
        _form.update { it.copy(planWhen = planWhen, dateError = null, clockError = null) }
    }

    fun setDate(date: String) {
        _form.update { it.copy(date = date, dateError = null) }
    }

    fun setClock(clock: String) {
        _form.update { it.copy(clock = clock, clockError = null) }
    }

    fun plan() {
        val form = _form.value
        val request =
            try {
                form.toRequest()
            } catch (ex: IllegalArgumentException) {
                val message = ex.message
                _form.update {
                    if (message == DATE_ERROR) {
                        it.copy(dateError = message, clockError = null)
                    } else {
                        it.copy(clockError = message, dateError = null)
                    }
                }
                return
            }
        viewModelScope.launch {
            _state.value = JourneyUiState.Loading
            _disruptions.value = PlannerDisruptionState.Idle
            planJourney(request).fold(
                onSuccess = { response ->
                    _state.value = JourneyUiState.Result(response)
                    if (response.status == "ITINERARIES") {
                        loadDisruptions(response)
                    }
                },
                onFailure = { throwable ->
                    val error =
                        (throwable as? RepositoryException)?.error
                            ?: AppError.Unknown(throwable.message ?: "Unknown failure")
                    _state.value =
                        JourneyUiState.Error(
                            error = error,
                            offline = error.isOffline(),
                        )
                },
            )
        }
    }

    private suspend fun loadDisruptions(response: JourneyPlanResponse) {
        _disruptions.value = PlannerDisruptionState.Loading
        val feed = alertsFeed()
        val operatorOnly = feed.providerId != DemoRealtimeFeeds.alerts.providerId
        getDisruptions().fold(
            onSuccess = { disruptions ->
                val operatorLoaded =
                    !operatorOnly || disruptions.feeds.any { it.providerId == feed.providerId }
                val alerts =
                    if (operatorOnly) {
                        disruptions.toServiceAlerts(listOf(feed.providerId))
                    } else {
                        disruptions.toServiceAlerts()
                    }
                if (!operatorLoaded || RealtimeFeedProbe.isUnloaded(disruptions) || RealtimeFeedProbe.isUnloaded(alerts)) {
                    _disruptions.value =
                        PlannerDisruptionState.Unavailable(
                            "No service-alerts feed is loaded for ${feed.providerId}. " +
                                "This is not an all-clear.",
                        )
                    return
                }
                val extraStops = listOfNotNull(_form.value.fromPin.stopId, _form.value.toPin.stopId)
                val matched =
                    response.itineraries.flatMap { itinerary ->
                        JourneyDisruptionMatch.matchingAlerts(alerts.alerts, itinerary.legs, extraStops)
                    }.distinctBy { it.entityId }
                _disruptions.value =
                    PlannerDisruptionState.Ready(
                        feedNote = feed.note,
                        freshness = alerts.freshness,
                        matched = matched,
                        loadedCount = alerts.alerts.size,
                    )
            },
            onFailure = { throwable ->
                val message =
                    (throwable as? RepositoryException)?.error?.let { error ->
                        when (error) {
                            is AppError.Network -> error.message
                            is AppError.Offline -> error.message
                            is AppError.Http -> "HTTP ${error.status}"
                            is AppError.Serialization -> error.message
                            is AppError.NotFound -> error.message
                            is AppError.Unknown -> error.message
                        }
                    } ?: (throwable.message ?: "Could not load disruptions")
                _disruptions.value = PlannerDisruptionState.Unavailable(message)
            },
        )
    }

    private fun alertsFeed(): DemoRealtimeFeeds.FeedRef {
        val providers =
            listOfNotNull(_form.value.fromPin.providerId, _form.value.toPin.providerId).distinct()
        val operators = providers.filterNot(ScheduleHonesty::looksSyntheticProvider)
        val operatorId = operators.singleOrNull()
        return if (operatorId != null) {
            DemoRealtimeFeeds.FeedRef(
                providerId = operatorId,
                feedId = "service-alerts",
                label = "$operatorId service alerts",
                note =
                    "Alerts requested for $operatorId. " +
                        "An unloaded feed is shown as unavailable, not as all-clear.",
            )
        } else {
            DemoRealtimeFeeds.alerts
        }
    }

    private fun loadNextDepartures(stops: List<SearchStopHit>) {
        departureJob?.cancel()
        val generation = departureGeneration
        departureJob =
            viewModelScope.launch {
                for (stop in stops.take(MAX_PLANNER_NEXT_DEPARTURES)) {
                    if (generation != departureGeneration) return@launch
                    val current = _search.value as? PlannerSearchState.Results ?: return@launch
                    if (current.nextDepartures[stop.id] is SearchStopNext.Ready ||
                        current.nextDepartures[stop.id] is SearchStopNext.Unavailable
                    ) {
                        continue
                    }
                    val loaded = loadStopNext(stop.id)
                    if (generation != departureGeneration) return@launch
                    val latest = _search.value as? PlannerSearchState.Results ?: return@launch
                    _search.value = latest.copy(nextDepartures = latest.nextDepartures + (stop.id to loaded))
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

    companion object {
        const val MAX_PLANNER_NEXT_DEPARTURES = 20
    }
}

internal fun JourneyPlannerForm.toRequest(): JourneyPlanRequest {
    val instant =
        when (planWhen) {
            PlanWhen.LEAVE_NOW -> null
            PlanWhen.DEPART_AT, PlanWhen.ARRIVE_BY -> dublinInstant(dublinDate(date), clock)
        }
    return JourneyPlanRequest(
        fromLat = fromPin.lat,
        fromLon = fromPin.lon,
        toLat = toPin.lat,
        toLon = toPin.lon,
        departAt = if (planWhen == PlanWhen.DEPART_AT) instant else null,
        arriveBy = if (planWhen == PlanWhen.ARRIVE_BY) instant else null,
    )
}

internal fun itineraryServiceDate(
    startTime: String?,
    timeZone: String? = null,
): String? {
    val raw = startTime?.trim().orEmpty()
    if (raw.isEmpty()) return null
    return runCatching {
        java.time.Instant.parse(raw).atZone(plannerZone(timeZone)).toLocalDate().toString()
    }.getOrNull()
}

internal fun plannerZone(timeZone: String?): ZoneId {
    val published = timeZone?.trim().orEmpty()
    if (published.isEmpty()) return DUBLIN
    return runCatching { ZoneId.of(published) }.getOrDefault(DUBLIN)
}

internal fun dublinDate(raw: String): LocalDate =
    try {
        LocalDate.parse(raw.trim())
    } catch (_: DateTimeParseException) {
        throw IllegalArgumentException(DATE_ERROR)
    }

internal fun dublinInstant(
    date: LocalDate,
    clock: String,
): String {
    val time =
        try {
            LocalTime.parse(clock.trim(), CLOCK)
        } catch (_: DateTimeParseException) {
            throw IllegalArgumentException("Enter a Europe/Dublin time as HH:mm.")
        }
    return date.atTime(time).atZone(DUBLIN).toInstant().toString()
}

internal fun DemoPins.Pin.toEndpoint(): PlannerEndpoint =
    PlannerEndpoint(
        label = label,
        lat = lat,
        lon = lon,
        note = note,
        stopId = stopId,
        providerId = providerId,
    )

internal fun SearchStopHit.toEndpoint(): PlannerEndpoint? {
    val coordinate = publishedStopCoordinate(lat, lon) ?: return null
    val stopLat = coordinate.first
    val stopLon = coordinate.second
    val source =
        ScheduleHonesty.scheduleSourceNote(listOf(providerId))
            ?: "Published stop coordinates."
    return PlannerEndpoint(
        label = name,
        lat = stopLat,
        lon = stopLon,
        note = "Stop coordinates from the published schedule. $source",
        stopId = id,
        providerId = providerId,
    )
}

private val DUBLIN: ZoneId = ZoneId.of("Europe/Dublin")
private val CLOCK: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
internal const val DATE_ERROR = "Enter a date as YYYY-MM-DD."
