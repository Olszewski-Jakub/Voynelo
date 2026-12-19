package com.sethlen.voynelo.ui.trip // pragma: allowlist secret

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sethlen.voynelo.data.schedule.CanonicalId // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.AppError // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetTripDetailFetchUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ScheduleDataSource // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ScheduleFetch // pragma: allowlist secret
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
        val loadingMoreStops: Boolean = false, // pragma: allowlist secret
        val loadingMoreShape: Boolean = false, // pragma: allowlist secret
        val fromCache: Boolean = false, // pragma: allowlist secret
        val scheduleCacheStale: Boolean = false, // pragma: allowlist secret
        val fetchedAtEpochMs: Long = 0L,
    ) : TripDetailUiState
}

class TripDetailViewModel(
    private val getTripDetail: GetTripDetailFetchUseCase,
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
                onSuccess = { fetch ->
                    _state.value =
                        TripDetailUiState.Content(
                            trip = fetch.data,
                            fromCache = fetch.source == ScheduleDataSource.CACHE,
                            scheduleCacheStale = fetch.source == ScheduleDataSource.STALE,
                            fetchedAtEpochMs = fetch.fetchedAtEpochMs,
                        )
                },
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

    fun loadMoreStops() {
        val content = _state.value as? TripDetailUiState.Content ?: return
        val id = tripId ?: return
        if (!content.trip.stopTimesTruncated || content.loadingMoreStops) return
        if (content.trip.stopTimes.size >= 10_000) return
        _state.value = content.copy(loadingMoreStops = true)
        val requestedDate = _tripDate.value.trim().ifEmpty { null }
        viewModelScope.launch {
            getTripDetail(
                id.providerId,
                id.feedId,
                id.externalId,
                requestedDate,
                content.trip.stopTimes.size,
            ).fold(
                onSuccess = { page ->
                    val latest = _state.value as? TripDetailUiState.Content ?: return@fold
                    val seen = latest.trip.stopTimes.map { it.stopSequence }.toSet()
                    val merged = latest.trip.stopTimes + page.data.stopTimes.filter { it.stopSequence !in seen }
                    _state.value =
                        latest.withTripPage(page).copy(
                            trip =
                                latest.trip.copy(
                                    stopTimes = merged,
                                    stopTimesTruncated = page.data.stopTimesTruncated && merged.size < 10_000,
                                ),
                            loadingMoreStops = false, // pragma: allowlist secret
                        )
                },
                onFailure = {
                    val latest = _state.value as? TripDetailUiState.Content ?: return@fold
                    _state.value = latest.copy(loadingMoreStops = false) // pragma: allowlist secret
                },
            )
        }
    }

    fun loadMoreShape() {
        val content = _state.value as? TripDetailUiState.Content ?: return
        val id = tripId ?: return
        if (!content.trip.shapeTruncated || content.loadingMoreShape) return
        if (content.trip.shape.size >= 10_000) return
        _state.value = content.copy(loadingMoreShape = true)
        val requestedDate = _tripDate.value.trim().ifEmpty { null }
        viewModelScope.launch {
            getTripDetail(
                id.providerId,
                id.feedId,
                id.externalId,
                requestedDate,
                0,
                content.trip.shape.size,
            ).fold(
                onSuccess = { page ->
                    val latest = _state.value as? TripDetailUiState.Content ?: return@fold
                    val seen = latest.trip.shape.map { it.sequence }.toSet()
                    val shape = latest.trip.shape + page.data.shape.filter { it.sequence !in seen }
                    _state.value =
                        latest.withTripPage(page).copy(
                            trip =
                                latest.trip.copy(
                                    shape = shape,
                                    shapeTruncated = page.data.shapeTruncated && shape.size < 10_000,
                                ),
                            loadingMoreShape = false, // pragma: allowlist secret
                        )
                },
                onFailure = {
                    val latest = _state.value as? TripDetailUiState.Content ?: return@fold
                    _state.value = latest.copy(loadingMoreShape = false) // pragma: allowlist secret
                },
            )
        }
    }
}

private fun TripDetailUiState.Content.withTripPage(page: ScheduleFetch<TripDetail>): TripDetailUiState.Content {
    val cached = page.source == ScheduleDataSource.CACHE || page.source == ScheduleDataSource.STALE
    if (!cached) return this
    return copy(
        fromCache = fromCache || page.source == ScheduleDataSource.CACHE,
        scheduleCacheStale = scheduleCacheStale || page.source == ScheduleDataSource.STALE,
        fetchedAtEpochMs = if (fetchedAtEpochMs > 0L) fetchedAtEpochMs else page.fetchedAtEpochMs,
    )
}
