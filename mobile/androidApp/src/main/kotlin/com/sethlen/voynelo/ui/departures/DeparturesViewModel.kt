package com.sethlen.voynelo.ui.departures // pragma: allowlist secret

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sethlen.voynelo.data.FreshnessKind // pragma: allowlist secret
import com.sethlen.voynelo.data.parseFreshness // pragma: allowlist secret
import com.sethlen.voynelo.data.schedule.CanonicalId // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.local.FavouritesRepository // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.AppError // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.DeparturesQuery // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetStopDeparturesUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ScheduleDataSource // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ScheduledDeparture // pragma: allowlist secret
import com.sethlen.voynelo.ui.isOffline // pragma: allowlist secret
import com.sethlen.voynelo.ui.nearby.toAppError // pragma: allowlist secret
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface DeparturesUiState {
    data object Loading : DeparturesUiState

    data class Empty(
        val stopName: String,
        val freshness: FreshnessKind,
        val serviceDate: String?,
        val timeZone: String?,
        val isFavourite: Boolean,
        val fromCache: Boolean,
        val scheduleCacheStale: Boolean,
        val fetchedAtEpochMs: Long,
    ) : DeparturesUiState

    data class Error(
        val error: AppError,
        val offline: Boolean,
    ) : DeparturesUiState

    data class Content(
        val stopName: String,
        val serviceDate: String,
        val timeZone: String,
        val freshness: FreshnessKind,
        val departures: List<ScheduledDeparture>,
        val isFavourite: Boolean,
        val showStaleBanner: Boolean,
        val fromCache: Boolean,
        val scheduleCacheStale: Boolean,
        val fetchedAtEpochMs: Long,
    ) : DeparturesUiState
}

class DeparturesViewModel(
    private val getStopDepartures: GetStopDeparturesUseCase,
    private val favouritesRepository: FavouritesRepository,
    private val stopIdRaw: String,
    private val stopNameHint: String?,
) : ViewModel() {
    private val stopId = CanonicalId.parse(stopIdRaw)

    private val _state = MutableStateFlow<DeparturesUiState>(DeparturesUiState.Loading)
    val state: StateFlow<DeparturesUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            if (stopId == null) {
                _state.value =
                    DeparturesUiState.Error(
                        error = AppError.Unknown("Invalid stop id: $stopIdRaw"),
                        offline = false, // pragma: allowlist secret
                    )
                return@launch
            }
            _state.value = DeparturesUiState.Loading
            val favourited = favouritesRepository.isStopFavourite(stopIdRaw)
            val query =
                DeparturesQuery(
                    providerId = stopId.providerId,
                    feedId = stopId.feedId,
                    externalId = stopId.externalId,
                )
            getStopDepartures(query).fold(
                onSuccess = { fetch ->
                    val response = fetch.data
                    val freshness = parseFreshness(response.freshness)
                    val rowStale =
                        response.departures.any {
                            parseFreshness(it.freshness) == FreshnessKind.STALE
                        }
                    val fromCache = fetch.source == ScheduleDataSource.CACHE
                    val scheduleCacheStale = fetch.source == ScheduleDataSource.STALE
                    if (response.departures.isEmpty()) {
                        _state.value =
                            DeparturesUiState.Empty(
                                stopName = response.stopName.ifBlank { stopNameHint ?: stopIdRaw },
                                freshness = freshness,
                                serviceDate = response.serviceDate,
                                timeZone = response.timeZone,
                                isFavourite = favourited,
                                fromCache = fromCache,
                                scheduleCacheStale = scheduleCacheStale,
                                fetchedAtEpochMs = fetch.fetchedAtEpochMs,
                            )
                    } else {
                        _state.value =
                            DeparturesUiState.Content(
                                stopName = response.stopName,
                                serviceDate = response.serviceDate,
                                timeZone = response.timeZone,
                                freshness = freshness,
                                departures = response.departures,
                                isFavourite = favourited,
                                showStaleBanner =
                                    freshness == FreshnessKind.STALE || rowStale,
                                fromCache = fromCache,
                                scheduleCacheStale = scheduleCacheStale,
                                fetchedAtEpochMs = fetch.fetchedAtEpochMs,
                            )
                    }
                },
                onFailure = { throwable ->
                    val error = throwable.toAppError()
                    _state.value =
                        DeparturesUiState.Error(
                            error = error,
                            offline = error.isOffline(),
                        )
                },
            )
        }
    }

    fun toggleFavourite() {
        if (stopId == null) return
        viewModelScope.launch {
            val displayName =
                when (val ui = _state.value) {
                    is DeparturesUiState.Content -> ui.stopName
                    is DeparturesUiState.Empty -> ui.stopName
                    else -> stopNameHint ?: stopIdRaw
                }
            if (favouritesRepository.isStopFavourite(stopIdRaw)) {
                favouritesRepository.removeStop(stopIdRaw)
            } else {
                favouritesRepository.addStop(
                    stopId = stopIdRaw,
                    name = displayName.ifBlank { stopIdRaw },
                    providerId = stopId.providerId,
                    feedId = stopId.feedId,
                )
            }
            val favourited = favouritesRepository.isStopFavourite(stopIdRaw)
            _state.update { ui ->
                when (ui) {
                    is DeparturesUiState.Content -> ui.copy(isFavourite = favourited)
                    is DeparturesUiState.Empty -> ui.copy(isFavourite = favourited)
                    else -> ui
                }
            }
        }
    }
}
