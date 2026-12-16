package com.sethlen.voynelo.ui.journey // pragma: allowlist secret

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sethlen.voynelo.data.schedule.DemoPins // pragma: allowlist secret
import com.sethlen.voynelo.data.schedule.JourneyApi // pragma: allowlist secret
import com.sethlen.voynelo.data.schedule.JourneyPlanRequestDto // pragma: allowlist secret
import com.sethlen.voynelo.data.schedule.JourneyPlanResponseDto // pragma: allowlist secret
import com.sethlen.voynelo.data.schedule.toJourneyAppError // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.AppError // pragma: allowlist secret
import com.sethlen.voynelo.ui.isOffline // pragma: allowlist secret
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface JourneyUiState {
    data object Idle : JourneyUiState

    data object Loading : JourneyUiState

    data class Error(
        val error: AppError,
        val offline: Boolean,
    ) : JourneyUiState

    data class Result(
        val response: JourneyPlanResponseDto,
    ) : JourneyUiState
}

class JourneyPlannerViewModel(
    private val journeyApi: JourneyApi,
) : ViewModel() {
    val fromPin = DemoPins.CollegeGreen
    val toPin = DemoPins.Harbour

    private val _state = MutableStateFlow<JourneyUiState>(JourneyUiState.Idle)
    val state: StateFlow<JourneyUiState> = _state.asStateFlow()

    fun plan() {
        viewModelScope.launch {
            _state.value = JourneyUiState.Loading
            val request =
                JourneyPlanRequestDto(
                    fromLat = fromPin.lat,
                    fromLon = fromPin.lon,
                    toLat = toPin.lat,
                    toLon = toPin.lon,
                )
            journeyApi.planJourney(request).fold(
                onSuccess = { _state.value = JourneyUiState.Result(it) },
                onFailure = { throwable ->
                    val error = throwable.toJourneyAppError()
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
