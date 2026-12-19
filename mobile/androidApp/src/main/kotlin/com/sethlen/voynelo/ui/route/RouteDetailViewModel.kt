package com.sethlen.voynelo.ui.route // pragma: allowlist secret

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sethlen.voynelo.data.schedule.CanonicalId // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.AppError // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetRouteDeparturesUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetRouteDetailUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.RouteDeparturesResponse // pragma: allowlist secret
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
        val timetable: RouteDeparturesResponse? = null,
    ) : RouteDetailUiState
}

class RouteDetailViewModel(
    private val getRouteDetail: GetRouteDetailUseCase,
    private val getRouteDepartures: GetRouteDeparturesUseCase,
    private val routeIdRaw: String,
) : ViewModel() {
    private val routeId = CanonicalId.parse(routeIdRaw)

    private val _state = MutableStateFlow<RouteDetailUiState>(RouteDetailUiState.Loading)
    val state: StateFlow<RouteDetailUiState> = _state.asStateFlow()

    private val _routeDate = MutableStateFlow("")
    val routeDate: StateFlow<String> = _routeDate.asStateFlow()

    private val _dateError = MutableStateFlow<String?>(null)
    val dateError: StateFlow<String?> = _dateError.asStateFlow()

    init {
        refresh()
    }

    fun setRouteDate(date: String) {
        _routeDate.value = date
        _dateError.value = null
    }

    fun showCurrentDate() {
        _routeDate.value = ""
        _dateError.value = null
        refresh()
    }

    fun showRouteDate() {
        val raw = _routeDate.value.trim()
        if (raw.isEmpty()) {
            showCurrentDate()
            return
        }
        val parsed = runCatching { java.time.LocalDate.parse(raw) }.getOrNull()
        if (parsed == null) {
            _dateError.value = "Enter a date as YYYY-MM-DD."
            return
        }
        _routeDate.value = parsed.toString()
        _dateError.value = null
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
            val requestedDate = _routeDate.value.trim().ifEmpty { null }
            if (requestedDate != null && runCatching { java.time.LocalDate.parse(requestedDate) }.isFailure) {
                _dateError.value = "Enter a date as YYYY-MM-DD."
                return@launch
            }
            _state.value = RouteDetailUiState.Loading
            getRouteDetail(routeId.providerId, routeId.feedId, routeId.externalId, requestedDate).fold(
                onSuccess = { route ->
                    val timetable =
                        getRouteDepartures(
                            routeId.providerId,
                            routeId.feedId,
                            routeId.externalId,
                            requestedDate ?: route.serviceDate,
                        ).getOrNull()
                    _state.value = RouteDetailUiState.Content(route, timetable)
                },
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
