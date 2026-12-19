package com.sethlen.voynelo.ui.stop // pragma: allowlist secret

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sethlen.voynelo.data.schedule.CanonicalId // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.AppError // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetStopDetailUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.StopDetail // pragma: allowlist secret
import com.sethlen.voynelo.ui.isOffline // pragma: allowlist secret
import com.sethlen.voynelo.ui.nearby.toAppError // pragma: allowlist secret
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface StopDetailUiState {
    data object Loading : StopDetailUiState

    data class Error(
        val error: AppError,
        val offline: Boolean,
    ) : StopDetailUiState

    data class Content(
        val stop: StopDetail,
    ) : StopDetailUiState
}

class StopDetailViewModel(
    private val getStopDetail: GetStopDetailUseCase,
    private val stopIdRaw: String,
) : ViewModel() {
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
                onSuccess = { _state.value = StopDetailUiState.Content(it) },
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
}
