package com.sethlen.voynelo.ui.journey // pragma: allowlist secret

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sethlen.voynelo.data.schedule.DemoPins // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.RepositoryException // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.AppError // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.JourneyPlanRequest // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.JourneyPlanResponse // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.PlanJourneyUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ScheduleHonesty // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.SearchScheduleUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.SearchStopHit // pragma: allowlist secret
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
)

data class JourneyPlannerForm(
    val fromPin: PlannerEndpoint = DemoPins.CollegeGreen.toEndpoint(),
    val toPin: PlannerEndpoint = DemoPins.Harbour.toEndpoint(),
    val planWhen: PlanWhen = PlanWhen.LEAVE_NOW,
    val clock: String = "09:00",
    val clockError: String? = null,
)

sealed interface PlannerSearchState {
    data object Idle : PlannerSearchState

    data object Loading : PlannerSearchState

    data class Empty(val query: String) : PlannerSearchState

    data class Error(val message: String) : PlannerSearchState

    data class Results(val stops: List<SearchStopHit>) : PlannerSearchState
}

class JourneyPlannerViewModel(
    private val planJourney: PlanJourneyUseCase,
    private val searchSchedule: SearchScheduleUseCase,
) : ViewModel() {
    private val _form = MutableStateFlow(JourneyPlannerForm())
    val form: StateFlow<JourneyPlannerForm> = _form.asStateFlow()

    private val _state = MutableStateFlow<JourneyUiState>(JourneyUiState.Idle)
    val state: StateFlow<JourneyUiState> = _state.asStateFlow()

    private val _search = MutableStateFlow<PlannerSearchState>(PlannerSearchState.Idle)
    val search: StateFlow<PlannerSearchState> = _search.asStateFlow()
    private var searchJob: Job? = null

    fun swapEnds() {
        _form.update { current ->
            current.copy(fromPin = current.toPin, toPin = current.fromPin, clockError = null)
        }
        _state.value = JourneyUiState.Idle
    }

    fun setFrom(endpoint: PlannerEndpoint) {
        _form.update { it.copy(fromPin = endpoint, clockError = null) }
        _state.value = JourneyUiState.Idle
    }

    fun setTo(endpoint: PlannerEndpoint) {
        _form.update { it.copy(toPin = endpoint, clockError = null) }
        _state.value = JourneyUiState.Idle
    }

    fun searchStops(query: String) {
        val trimmed = query.trim()
        searchJob?.cancel()
        if (trimmed.length < 2) {
            _search.value = PlannerSearchState.Idle
            return
        }
        searchJob =
            viewModelScope.launch {
                delay(250)
                _search.value = PlannerSearchState.Loading
                searchSchedule(trimmed).fold(
                    onSuccess = { response ->
                        val stops = response.stops.filter { it.lat != null && it.lon != null }
                        _search.value =
                            if (stops.isEmpty()) {
                                PlannerSearchState.Empty(trimmed)
                            } else {
                                PlannerSearchState.Results(stops)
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

    fun setPlanWhen(planWhen: PlanWhen) {
        _form.update { it.copy(planWhen = planWhen, clockError = null) }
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
                _form.update { it.copy(clockError = ex.message) }
                return
            }
        viewModelScope.launch {
            _state.value = JourneyUiState.Loading
            planJourney(request).fold(
                onSuccess = { _state.value = JourneyUiState.Result(it) },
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
}

internal fun JourneyPlannerForm.toRequest(
    today: LocalDate = LocalDate.now(DUBLIN),
): JourneyPlanRequest {
    val instant =
        when (planWhen) {
            PlanWhen.LEAVE_NOW -> null
            PlanWhen.DEPART_AT, PlanWhen.ARRIVE_BY -> dublinInstant(today, clock)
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
    PlannerEndpoint(label = label, lat = lat, lon = lon, note = note)

internal fun SearchStopHit.toEndpoint(): PlannerEndpoint? {
    val stopLat = lat ?: return null
    val stopLon = lon ?: return null
    val source =
        ScheduleHonesty.scheduleSourceNote(listOf(providerId))
            ?: "Published stop coordinates."
    return PlannerEndpoint(
        label = name,
        lat = stopLat,
        lon = stopLon,
        note = "Stop coordinates from the published schedule. $source",
    )
}

private val DUBLIN: ZoneId = ZoneId.of("Europe/Dublin")
private val CLOCK: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
