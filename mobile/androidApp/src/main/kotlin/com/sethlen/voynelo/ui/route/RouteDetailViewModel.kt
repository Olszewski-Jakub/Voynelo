package com.sethlen.voynelo.ui.route // pragma: allowlist secret

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sethlen.voynelo.data.schedule.CanonicalId // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.AppError // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetRouteDetailUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.RouteDetail // pragma: allowlist secret
import com.sethlen.voynelo.ui.isOffline // pragma: allowlist secret
import com.sethlen.voynelo.ui.nearby.toAppError // pragma: allowlist secret
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface RouteDetailUiState {
    data object Loading : RouteDetailUiState

    data class Error(
        val error: AppError,
        val offline: Boolean,
    ) : RouteDetailUiState

    data class Content(
        val route: RouteDetail,
    ) : RouteDetailUiState
}

class RouteDetailViewModel(
    private val getRouteDetail: GetRouteDetailUseCase,
    private val routeIdRaw: String,
) : ViewModel() {
    private val routeId = CanonicalId.parse(routeIdRaw)

    private val _state = MutableStateFlow<RouteDetailUiState>(RouteDetailUiState.Loading)
    val state: StateFlow<RouteDetailUiState> = _state.asStateFlow()

    init {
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
            _state.value = RouteDetailUiState.Loading
            getRouteDetail(routeId.providerId, routeId.feedId, routeId.externalId).fold(
                onSuccess = { _state.value = RouteDetailUiState.Content(it) },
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
}
