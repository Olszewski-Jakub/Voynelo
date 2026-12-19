package com.sethlen.voynelo.ui.trip // pragma: allowlist secret

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sethlen.voynelo.data.schedule.CanonicalId // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.AppError // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetTripDetailUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.TripDetail // pragma: allowlist secret
import com.sethlen.voynelo.ui.isOffline // pragma: allowlist secret
import com.sethlen.voynelo.ui.nearby.toAppError // pragma: allowlist secret
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface TripDetailUiState {
    data object Loading : TripDetailUiState

    data class Error(
        val error: AppError,
        val offline: Boolean,
    ) : TripDetailUiState

    data class Content(
        val trip: TripDetail,
    ) : TripDetailUiState
}

class TripDetailViewModel(
    private val getTripDetail: GetTripDetailUseCase,
    private val tripIdRaw: String,
    private val serviceDateRaw: String? = null,
) : ViewModel() {
    private val tripId = CanonicalId.parse(tripIdRaw)

    private val _state = MutableStateFlow<TripDetailUiState>(TripDetailUiState.Loading)
    val state: StateFlow<TripDetailUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            if (tripId == null) {
                _state.value =
                    TripDetailUiState.Error(
                        error = AppError.Unknown("Invalid trip id: $tripIdRaw"),
                        offline = false, // pragma: allowlist secret
                    )
                return@launch
            }
            _state.value = TripDetailUiState.Loading
            getTripDetail(
                tripId.providerId,
                tripId.feedId,
                tripId.externalId,
                serviceDateRaw?.takeIf { it.isNotBlank() },
            ).fold(
                onSuccess = { _state.value = TripDetailUiState.Content(it) },
                onFailure = { throwable ->
                    val error = throwable.toAppError()
                    _state.value =
                        TripDetailUiState.Error(
                            error = error,
                            offline = error.isOffline(),
                        )
                },
            )
        }
    }
}
