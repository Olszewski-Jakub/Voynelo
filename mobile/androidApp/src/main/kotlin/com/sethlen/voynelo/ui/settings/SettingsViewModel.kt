package com.sethlen.voynelo.ui.settings // pragma: allowlist secret

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sethlen.voynelo.shared.data.RepositoryException // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.AppError // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.CapabilitiesSnapshot // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.CoverageProvider // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.CoverageRegion // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetCapabilitiesUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetCoverageUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ScheduleHonesty // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedAgencyUrl // pragma: allowlist secret
import com.sethlen.voynelo.ui.isOffline // pragma: allowlist secret
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Local-only favourites privacy copy — product policy, not region-specific. */
const val LOCAL_FAVOURITES_PRIVACY_NOTE =
    "Favourites and recent history stay on this device. No account is required, and " +
        "precise travel history is not uploaded by default."

sealed interface SettingsUiState {
    data object Loading : SettingsUiState

    data class Empty(
        val privacyNote: String,
        val message: String,
    ) : SettingsUiState

    data class Error(
        val error: AppError,
        val offline: Boolean,
        val privacyNote: String,
    ) : SettingsUiState

    data class Content(
        val privacyNote: String,
        val coverageNotes: List<String>,
        val regions: List<SettingsRegionSection>,
        val capabilityLoads: List<SettingsCapabilitiesSection>,
        val capabilityErrors: List<String>,
        val publishedSchedules: List<SettingsPublishedSchedule> = emptyList(),
        val offline: Boolean = false, // pragma: allowlist secret
    ) : SettingsUiState
}

data class SettingsRegionSection(
    val regionId: String,
    val name: String,
    val countryCode: String,
    val coveragePolicy: String,
    val syntheticLabelled: Boolean,
    val attributions: List<String>,
    val providers: List<SettingsProviderAttribution>,
)

data class SettingsProviderAttribution(
    val providerId: String,
    val name: String,
    val attribution: String?,
    val licenseStatus: String?,
    val liveFeedsVerified: Boolean,
    val syntheticLabelled: Boolean,
)

data class SettingsCapabilitiesSection(
    val regionId: String,
    val implemented: List<String>,
    val planned: List<String>,
    val attributions: List<String>,
    val licenseStatuses: List<SettingsLicenseRow>,
    val notes: List<String>,
)

data class SettingsLicenseRow(
    val providerId: String,
    val licenseStatus: String,
    val liveFeedsVerified: Boolean,
)

data class SettingsPublishedSchedule(
    val providerId: String,
    val feedId: String,
    val publisherName: String,
    val publisherUrl: String?,
    val feedVersion: String?,
    val feedLang: String?,
    val feedStartDate: String?,
    val feedEndDate: String?,
)

class SettingsViewModel(
    private val getCoverage: GetCoverageUseCase,
    private val getCapabilities: GetCapabilitiesUseCase,
) : ViewModel() {
    private val _state = MutableStateFlow<SettingsUiState>(SettingsUiState.Loading)
    val state: StateFlow<SettingsUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.value = SettingsUiState.Loading
            getCoverage().fold(
                onSuccess = { coverage ->
                    if (coverage.regions.isEmpty()) {
                        _state.value =
                            SettingsUiState.Empty(
                                privacyNote = LOCAL_FAVOURITES_PRIVACY_NOTE,
                                message = "No regions returned from coverage. Attribution is unavailable.",
                            )
                        return@fold
                    }
                    val capabilityResults = loadCapabilitiesForRegions(coverage.regions.map { it.id })
                    val capabilityLoads =
                        capabilityResults.mapNotNull { (regionId, result) ->
                            result.getOrNull()?.toSection(regionId)
                        }
                    val capabilityErrors =
                        capabilityResults.mapNotNull { (regionId, result) ->
                            result.exceptionOrNull()?.let { throwable ->
                                val detail =
                                    (throwable as? RepositoryException)?.error?.let { err ->
                                        when (err) {
                                            is AppError.Http -> "HTTP ${err.status}"
                                            is AppError.Network, is AppError.Offline -> "offline/unreachable"
                                            else -> err.toString()
                                        }
                                    } ?: (throwable.message ?: "unknown error")
                                "Capabilities for $regionId unavailable ($detail)."
                            }
                        }
                    _state.value =
                        SettingsUiState.Content(
                            privacyNote = LOCAL_FAVOURITES_PRIVACY_NOTE,
                            coverageNotes = coverage.notes,
                            regions = coverage.regions.map { it.toSection() },
                            publishedSchedules =
                                coverage.publishedSchedules.mapNotNull { feed ->
                                    val name = feed.publisherName.trim().takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                                    SettingsPublishedSchedule(
                                        providerId = feed.providerId,
                                        feedId = feed.feedId,
                                        publisherName = name,
                                        publisherUrl = publishedAgencyUrl(feed.publisherUrl),
                                        feedVersion = feed.feedVersion?.trim()?.takeIf { it.isNotEmpty() },
                                        feedLang = feed.feedLang?.trim()?.takeIf { it.isNotEmpty() },
                                        feedStartDate = feed.feedStartDate?.trim()?.takeIf { it.isNotEmpty() },
                                        feedEndDate = feed.feedEndDate?.trim()?.takeIf { it.isNotEmpty() },
                                    )
                                },
                            capabilityLoads = capabilityLoads,
                            capabilityErrors = capabilityErrors,
                            offline = false, // pragma: allowlist secret
                        )
                },
                onFailure = { throwable ->
                    val error =
                        (throwable as? RepositoryException)?.error
                            ?: AppError.Unknown(throwable.message ?: "Unknown error")
                    _state.value =
                        SettingsUiState.Error(
                            error = error,
                            offline = error.isOffline(), // pragma: allowlist secret
                            privacyNote = LOCAL_FAVOURITES_PRIVACY_NOTE,
                        )
                },
            )
        }
    }

    private suspend fun loadCapabilitiesForRegions(regionIds: List<String>): List<Pair<String, Result<CapabilitiesSnapshot>>> =
        coroutineScope {
            regionIds
                .map { regionId ->
                    async {
                        regionId to getCapabilities(regionId)
                    }
                }.awaitAll()
        }
}

private fun CoverageRegion.toSection(): SettingsRegionSection {
    val providerRows = providers.map { it.toAttributionRow() }
    return SettingsRegionSection(
        regionId = id,
        name = name,
        countryCode = countryCode,
        coveragePolicy = coveragePolicy,
        syntheticLabelled =
            looksSynthetic(id, name, coveragePolicy) ||
                providerRows.any { it.syntheticLabelled },
        attributions = attributions.ifEmpty { providerRows.mapNotNull { it.attribution } }.distinct(),
        providers = providerRows,
    )
}

private fun CoverageProvider.toAttributionRow(): SettingsProviderAttribution =
    SettingsProviderAttribution(
        providerId = id,
        name = name,
        attribution = attribution,
        licenseStatus = licenseStatus,
        liveFeedsVerified = liveFeedsVerified,
        syntheticLabelled = looksSynthetic(id, name, licenseStatus),
    )

private fun CapabilitiesSnapshot.toSection(fallbackRegionId: String): SettingsCapabilitiesSection =
    SettingsCapabilitiesSection(
        regionId = region ?: fallbackRegionId,
        implemented = implemented,
        planned = planned,
        attributions = attributions,
        licenseStatuses =
            licenseStatuses.map {
                SettingsLicenseRow(
                    providerId = it.providerId,
                    licenseStatus = it.licenseStatus,
                    liveFeedsVerified = it.liveFeedsVerified,
                )
            },
        notes = notes,
    )

/**
 * Synthetic labelling from API fields only (ids, names, licence/policy strings).
 * No country-specific hardcoding in reusable presentation helpers.
 */
internal fun looksSynthetic(vararg values: String?): Boolean =
    ScheduleHonesty.looksSyntheticLabel(*values)
