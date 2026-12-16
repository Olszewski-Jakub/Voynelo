package com.sethlen.voynelo.ui.search // pragma: allowlist secret

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sethlen.voynelo.shared.domain.AppError // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.SearchResponse // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.SearchScheduleUseCase // pragma: allowlist secret
import com.sethlen.voynelo.ui.isOffline // pragma: allowlist secret
import com.sethlen.voynelo.ui.nearby.toAppError // pragma: allowlist secret
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface SearchUiState {
    data object Idle : SearchUiState

    data object Loading : SearchUiState

    data class Empty(
        val query: String,
    ) : SearchUiState

    data class Error(
        val error: AppError,
        val offline: Boolean,
    ) : SearchUiState

    data class Content(
        val result: SearchResponse,
    ) : SearchUiState
}

class SearchViewModel(
    private val searchSchedule: SearchScheduleUseCase,
) : ViewModel() {
    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _state = MutableStateFlow<SearchUiState>(SearchUiState.Idle)
    val state: StateFlow<SearchUiState> = _state.asStateFlow()

    private var searchJob: Job? = null

    fun onQueryChange(value: String) {
        _query.value = value
        searchJob?.cancel()
        if (value.isBlank()) {
            _state.value = SearchUiState.Idle
            return
        }
        searchJob =
            viewModelScope.launch {
                delay(250)
                _state.value = SearchUiState.Loading
                searchSchedule(value.trim()).fold(
                    onSuccess = { response ->
                        val empty = response.stops.isEmpty() && response.routes.isEmpty()
                        _state.value =
                            if (empty) {
                                SearchUiState.Empty(response.query)
                            } else {
                                SearchUiState.Content(response)
                            }
                    },
                    onFailure = { throwable ->
                        val error = throwable.toAppError()
                        _state.value =
                            SearchUiState.Error(
                                error = error,
                                offline = error.isOffline(),
                            )
                    },
                )
            }
    }
}
