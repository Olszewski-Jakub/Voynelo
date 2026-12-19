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
    serviceDateRaw: String? = null,
) : ViewModel() {
    private val tripId = CanonicalId.parse(tripIdRaw)

    private val _state = MutableStateFlow<TripDetailUiState>(TripDetailUiState.Loading)
    val state: StateFlow<TripDetailUiState> = _state.asStateFlow()

    private val _tripDate = MutableStateFlow(serviceDateRaw?.trim().orEmpty())
    val tripDate: StateFlow<String> = _tripDate.asStateFlow()

    private val _dateError = MutableStateFlow<String?>(null)
    val dateError: StateFlow<String?> = _dateError.asStateFlow()

    init {
        refresh()
    }

    fun setTripDate(date: String) {
        _tripDate.value = date
        _dateError.value = null
    }

    fun showCurrentDate() {
        _tripDate.value = ""
        _dateError.value = null
        refresh()
    }

    fun showTripDate() {
        val raw = _tripDate.value.trim()
        if (raw.isEmpty()) {
            showCurrentDate()
            return
        }
        val parsed = runCatching { java.time.LocalDate.parse(raw) }.getOrNull()
        if (parsed == null) {
            _dateError.value = "Enter a date as YYYY-MM-DD."
            return
        }
        _tripDate.value = parsed.toString()
        _dateError.value = null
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
            val requestedDate = _tripDate.value.trim().ifEmpty { null }
            if (requestedDate != null && runCatching { java.time.LocalDate.parse(requestedDate) }.isFailure) {
                _dateError.value = "Enter a date as YYYY-MM-DD."
                return@launch
            }
            _state.value = TripDetailUiState.Loading
            getTripDetail(
                tripId.providerId,
                tripId.feedId,
                tripId.externalId,
                requestedDate,
            ).fold(
                onSuccess = { _state.value = TripDetailUiState.Content(it) },
                onFailure = { throwable ->
                    val error = throwable.toAppError()
                    _state.value =
                        TripDetailUiState.Error(
                            error = error,
                            offline = error.isOffline(), // pragma: allowlist secret
                        )
                },
            )
        }
    }
}
