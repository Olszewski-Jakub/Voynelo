package com.sethlen.voynelo.ui.alerts // pragma: allowlist secret

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sethlen.voynelo.data.DemoRealtimeFeeds // pragma: allowlist secret
import com.sethlen.voynelo.data.FreshnessKind // pragma: allowlist secret
import com.sethlen.voynelo.data.parseFreshness // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.AppError // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetServiceAlertsUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ServiceAlert // pragma: allowlist secret
import com.sethlen.voynelo.ui.isOffline // pragma: allowlist secret
import com.sethlen.voynelo.ui.nearby.toAppError // pragma: allowlist secret
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface AlertsUiState {
    data object Loading : AlertsUiState

    data class Empty(
        val feedLabel: String,
        val feedNote: String,
        val freshness: FreshnessKind,
        val notes: List<String>,
        val sourceTimestamp: String?,
        val receivedAt: String?,
    ) : AlertsUiState

    data class Error(
        val error: AppError,
        val offline: Boolean,
        val feedLabel: String,
    ) : AlertsUiState

    data class Content(
        val feedLabel: String,
        val feedNote: String,
        val providerId: String,
        val feedId: String,
        val freshness: FreshnessKind,
        val alerts: List<ServiceAlert>,
        val notes: List<String>,
        val sourceTimestamp: String?,
        val receivedAt: String?,
        val showStaleBanner: Boolean,
    ) : AlertsUiState
}

class AlertsViewModel(
    private val getServiceAlerts: GetServiceAlertsUseCase,
) : ViewModel() {
    private val feed = DemoRealtimeFeeds.alerts

    private val _state = MutableStateFlow<AlertsUiState>(AlertsUiState.Loading)
    val state: StateFlow<AlertsUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.value = AlertsUiState.Loading
            getServiceAlerts(feed.providerId, feed.feedId).fold(
                onSuccess = { response ->
                    val freshness = parseFreshness(response.freshness)
                    if (response.alerts.isEmpty()) {
                        _state.value =
                            AlertsUiState.Empty(
                                feedLabel = feed.label,
                                feedNote = feed.note,
                                freshness = freshness,
                                notes = response.notes,
                                sourceTimestamp = response.sourceTimestamp,
                                receivedAt = response.receivedAt,
                            )
                    } else {
                        val rowStale =
                            response.alerts.any {
                                parseFreshness(it.freshness) == FreshnessKind.STALE
                            }
                        _state.value =
                            AlertsUiState.Content(
                                feedLabel = feed.label,
                                feedNote = feed.note,
                                providerId = response.providerId,
                                feedId = response.feedId,
                                freshness = freshness,
                                alerts = response.alerts,
                                notes = response.notes,
                                sourceTimestamp = response.sourceTimestamp,
                                receivedAt = response.receivedAt,
                                showStaleBanner = freshness == FreshnessKind.STALE || rowStale,
                            )
                    }
                },
                onFailure = { throwable ->
                    val error = throwable.toAppError()
                    _state.value =
                        AlertsUiState.Error(
                            error = error,
                            offline = error.isOffline(),
                            feedLabel = feed.label,
                        )
                },
            )
        }
    }
}
