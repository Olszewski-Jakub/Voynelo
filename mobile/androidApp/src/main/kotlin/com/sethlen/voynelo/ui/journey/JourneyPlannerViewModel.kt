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
import kotlinx.coroutines.launch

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

class JourneyPlannerViewModel(
    private val planJourney: PlanJourneyUseCase,
) : ViewModel() {
    val fromPin = DemoPins.CollegeGreen
    val toPin = DemoPins.Harbour

    private val _state = MutableStateFlow<JourneyUiState>(JourneyUiState.Idle)
    val state: StateFlow<JourneyUiState> = _state.asStateFlow()

    fun plan() {
        viewModelScope.launch {
            _state.value = JourneyUiState.Loading
            val request =
                JourneyPlanRequest(
                    fromLat = fromPin.lat,
                    fromLon = fromPin.lon,
                    toLat = toPin.lat,
                    toLon = toPin.lon,
                )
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
