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
import com.sethlen.voynelo.shared.domain.StopDeparturesResponse // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.remainingBoardFreshness // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.remainingDepartures // pragma: allowlist secret
import com.sethlen.voynelo.ui.isOffline // pragma: allowlist secret
import com.sethlen.voynelo.ui.nearby.toAppError // pragma: allowlist secret
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.ZoneId
import java.time.ZoneOffset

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
        val sourceTimestamp: String? = null,
        val receivedAt: String? = null,
        val platformCode: String? = null,
        val stopCode: String? = null,
        val translatedStopName: String? = null,
        val stopId: String? = null,
        val externalId: String? = null,
        val snapshotId: String? = null,
        val providerId: String? = null,
        val feedId: String? = null,
    ) : DeparturesUiState

    data class Error(
        val error: AppError,
        val offline: Boolean,
    ) : DeparturesUiState

    data class Content(
        val stopName: String,
        val serviceDate: String,
        val timeZone: String?,
        val freshness: FreshnessKind,
        val departures: List<ScheduledDeparture>,
        val isFavourite: Boolean,
        val showStaleBanner: Boolean,
        val fromCache: Boolean,
        val scheduleCacheStale: Boolean,
        val fetchedAtEpochMs: Long,
        val sourceTimestamp: String? = null,
        val receivedAt: String? = null,
        val platformCode: String? = null,
        val stopCode: String? = null,
        val translatedStopName: String? = null,
        val stopId: String? = null,
        val externalId: String? = null,
        val snapshotId: String? = null,
        val providerId: String? = null,
        val feedId: String? = null,
    ) : DeparturesUiState
}

class DeparturesViewModel(
    private val getStopDepartures: GetStopDeparturesUseCase,
    private val favouritesRepository: FavouritesRepository,
    private val stopIdRaw: String,
    private val stopNameHint: String?,
    private val initialServiceDate: String? = null,
    private val clock: Clock = Clock.systemUTC(),
) : ViewModel() {
    private val stopId = CanonicalId.parse(stopIdRaw)

    private val _state = MutableStateFlow<DeparturesUiState>(DeparturesUiState.Loading)
    val state: StateFlow<DeparturesUiState> = _state.asStateFlow()

    private val _boardDate = MutableStateFlow("")
    val boardDate: StateFlow<String> = _boardDate.asStateFlow()

    private val _dateError = MutableStateFlow<String?>(null)
    val dateError: StateFlow<String?> = _dateError.asStateFlow()

    init {
        publishedInitialServiceDate(initialServiceDate)?.let { _boardDate.value = it }
        refresh()
    }

    fun setBoardDate(date: String) {
        _boardDate.value = date
        _dateError.value = null
    }

    fun showCurrentBoard() {
        _boardDate.value = ""
        _dateError.value = null
        refresh()
    }

    fun showBoardDate() {
        val raw = _boardDate.value.trim()
        if (raw.isEmpty()) {
            showCurrentBoard()
            return
        }
        val parsed = runCatching { java.time.LocalDate.parse(raw) }.getOrNull()
        if (parsed == null) {
            _dateError.value = "Enter a date as YYYY-MM-DD."
            return
        }
        _boardDate.value = parsed.toString()
        _dateError.value = null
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
            val requestedDate = _boardDate.value.trim().ifEmpty { null }
            if (requestedDate != null && runCatching { java.time.LocalDate.parse(requestedDate) }.isFailure) {
                _dateError.value = "Enter a date as YYYY-MM-DD."
                return@launch
            }
            _state.value = DeparturesUiState.Loading
            val favourited = favouritesRepository.isStopFavourite(stopIdRaw)
            val query =
                DeparturesQuery(
                    providerId = stopId.providerId,
                    feedId = stopId.feedId,
                    externalId = stopId.externalId,
                    serviceDate = requestedDate,
                )
            getStopDepartures(query).fold(
                onSuccess = { fetch ->
                    val response = fetch.data
                    val visible = remainingBoardDepartures(response, clock)
                    val freshness =
                        parseFreshness(remainingBoardFreshness(response.freshness, visible))
                    val rowStale =
                        visible.any {
                            parseFreshness(it.freshness) == FreshnessKind.STALE
                        }
                    val fromCache = fetch.source == ScheduleDataSource.CACHE
                    val scheduleCacheStale = fetch.source == ScheduleDataSource.STALE
                    if (visible.isEmpty()) {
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
                                sourceTimestamp = response.sourceTimestamp,
                                receivedAt = response.receivedAt,
                                platformCode = response.platformCode,
                                stopCode = response.stopCode,
                                translatedStopName = response.translatedStopName,
                                stopId = response.stopId,
                                externalId = response.externalId,
                                snapshotId = response.snapshotId,
                                providerId = response.providerId,
                                feedId = response.feedId,
                            )
                    } else {
                        _state.value =
                            DeparturesUiState.Content(
                                stopName = response.stopName,
                                serviceDate = response.serviceDate,
                                timeZone = response.timeZone,
                                freshness = freshness,
                                departures = visible,
                                isFavourite = favourited,
                                showStaleBanner =
                                    freshness == FreshnessKind.STALE || rowStale,
                                fromCache = fromCache,
                                scheduleCacheStale = scheduleCacheStale,
                                fetchedAtEpochMs = fetch.fetchedAtEpochMs,
                                sourceTimestamp = response.sourceTimestamp,
                                receivedAt = response.receivedAt,
                                platformCode = response.platformCode,
                                stopCode = response.stopCode,
                                translatedStopName = response.translatedStopName,
                                stopId = response.stopId,
                                externalId = response.externalId,
                                snapshotId = response.snapshotId,
                                providerId = response.providerId,
                                feedId = response.feedId,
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

private fun remainingBoardDepartures(
    response: StopDeparturesResponse,
    clock: Clock,
): List<ScheduledDeparture> {
    val boardZone = response.timeZone?.trim()?.takeIf { it.isNotEmpty() }
    if (boardZone != null) {
        val zone = runCatching { ZoneId.of(boardZone) }.getOrDefault(ZoneOffset.UTC)
        val localNow = clock.instant().atZone(zone)
        return remainingDepartures(
            departures = response.departures,
            boardServiceDate = response.serviceDate,
            currentServiceDate = localNow.toLocalDate().toString(),
            afterSeconds = localNow.toLocalTime().toSecondOfDay(),
        )
    }
    return response.departures.filter { row ->
        val zoneName = row.timeZone?.trim()?.takeIf { it.isNotEmpty() } ?: return@filter true
        val zone = runCatching { ZoneId.of(zoneName) }.getOrNull() ?: return@filter true
        val localNow = clock.instant().atZone(zone)
        val today = localNow.toLocalDate().toString()
        val afterSeconds = localNow.toLocalTime().toSecondOfDay()
        val rowDate = row.serviceDate ?: response.serviceDate
        when (rowDate) {
            today -> row.departureTimeSeconds >= afterSeconds
            else -> {
                val previous = localNow.toLocalDate().minusDays(1).toString()
                if (rowDate == previous) row.departureTimeSeconds >= 86_400 + afterSeconds else false // pragma: allowlist secret
            }
        }
    }
}

internal fun publishedInitialServiceDate(raw: String?): String? {
    val trimmed = raw?.trim().orEmpty()
    if (trimmed.isEmpty()) return null
    return runCatching { java.time.LocalDate.parse(trimmed).toString() }.getOrNull()
}
