package com.sethlen.voynelo.ui.journey // pragma: allowlist secret

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sethlen.voynelo.data.schedule.DemoPins // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.RepositoryException // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.AppError // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.JourneyPlanRequest // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.JourneyPlanResponse // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.PlanJourneyUseCase // pragma: allowlist secret
import com.sethlen.voynelo.ui.isOffline // pragma: allowlist secret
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

data class JourneyPlannerForm(
    val fromPin: DemoPins.Pin = DemoPins.CollegeGreen,
    val toPin: DemoPins.Pin = DemoPins.Harbour,
    val planWhen: PlanWhen = PlanWhen.LEAVE_NOW,
    val clock: String = "09:00",
    val clockError: String? = null,
)

class JourneyPlannerViewModel(
    private val planJourney: PlanJourneyUseCase,
) : ViewModel() {
    private val _form = MutableStateFlow(JourneyPlannerForm())
    val form: StateFlow<JourneyPlannerForm> = _form.asStateFlow()

    private val _state = MutableStateFlow<JourneyUiState>(JourneyUiState.Idle)
    val state: StateFlow<JourneyUiState> = _state.asStateFlow()

    fun swapEnds() {
        _form.update { current ->
            current.copy(fromPin = current.toPin, toPin = current.fromPin, clockError = null)
        }
        _state.value = JourneyUiState.Idle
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

private val DUBLIN: ZoneId = ZoneId.of("Europe/Dublin")
private val CLOCK: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
