package com.sethlen.voynelo // pragma: allowlist secret

import com.sethlen.voynelo.shared.data.CapabilitiesRepository // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.CoverageRepository // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.RepositoryException // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.AppError // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.CapabilitiesSnapshot // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.CoverageProvider // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.CoverageRegion // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.CoverageSnapshot // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.PublishedScheduleFeed // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetCapabilitiesUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetCoverageUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ProviderLicenseStatus // pragma: allowlist secret
import com.sethlen.voynelo.ui.settings.LOCAL_FAVOURITES_PRIVACY_NOTE // pragma: allowlist secret
import com.sethlen.voynelo.ui.settings.SettingsUiState // pragma: allowlist secret
import com.sethlen.voynelo.ui.settings.SettingsViewModel // pragma: allowlist secret
import com.sethlen.voynelo.ui.settings.looksSynthetic // pragma: allowlist secret
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse // pragma: allowlist secret
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun contentShowsPrivacyAttributionAndSyntheticLabel() {
        val coverage =
            CoverageSnapshot(
                regions =
                    listOf(
                        CoverageRegion(
                            id = "xx-aurora",
                            countryCode = "XX",
                            name = "Aurora Isles (Synthetic)",
                            timeZone = "UTC",
                            currency = "XXX",
                            coveragePolicy = "synthetic-only",
                            attributions = listOf("Synthetic Aurora attribution."),
                            providers =
                                listOf(
                                    CoverageProvider(
                                        id = "xx-aurora.transit",
                                        name = "Aurora Transit (Synthetic)",
                                        enabled = true,
                                        attribution = "Synthetic Aurora attribution.",
                                        licenseStatus = "synthetic-unverified",
                                        liveFeedsVerified = false, // pragma: allowlist secret
                                        feedCount = 4,
                                        livePollingEnabledFeeds = 0,
                                    ),
                                ),
                        ),
                    ),
                notes = listOf("Synthetic regions are not production coverage."),
                publishedSchedules =
                    listOf(
                        PublishedScheduleFeed(
                            providerId = "xx-aurora.transit",
                            feedId = "schedules",
                            publisherName = "Aurora SYNTHETIC DEMO pack (not NTA)",
                            publisherUrl = "https://example.invalid/aurora-transit",
                            feedVersion = "aurora-gtfs-2026.1-synthetic",
                            feedLang = "en",
                        ),
                    ),
            )
        val capabilities =
            CapabilitiesSnapshot(
                region = "xx-aurora",
                implemented = listOf("coverage", "favourites_local"),
                planned = listOf("live_nta"),
                attributions = listOf("Synthetic Aurora attribution."),
                licenseStatuses =
                    listOf(
                        ProviderLicenseStatus(
                            providerId = "xx-aurora.transit",
                            licenseStatus = "synthetic-unverified",
                            liveFeedsVerified = false, // pragma: allowlist secret
                        ),
                    ),
                notes = listOf("Live provider polling is disabled."),
            )
        val vm =
            SettingsViewModel(
                GetCoverageUseCase(FakeCoverageRepository(Result.success(coverage))),
                GetCapabilitiesUseCase(FakeCapabilitiesRepository(mapOf("xx-aurora" to Result.success(capabilities)))),
            )
        val state = vm.state.value as SettingsUiState.Content
        assertEquals(LOCAL_FAVOURITES_PRIVACY_NOTE, state.privacyNote)
        assertTrue(state.regions.single().syntheticLabelled)
        assertEquals(
            "synthetic-unverified",
            state.regions
                .single()
                .providers
                .single()
                .licenseStatus,
        )
        assertEquals("xx-aurora", state.capabilityLoads.single().regionId)
        assertEquals("Aurora SYNTHETIC DEMO pack (not NTA)", state.publishedSchedules.single().publisherName)
        assertEquals("en", state.publishedSchedules.single().feedLang)
        assertTrue(
            state.capabilityLoads
                .single()
                .licenseStatuses
                .isNotEmpty(),
        )
        assertTrue(state.capabilityErrors.isEmpty())
    }

    @Test
    fun emptyWhenCoverageHasNoRegions() {
        val vm =
            SettingsViewModel(
                GetCoverageUseCase(FakeCoverageRepository(Result.success(CoverageSnapshot()))),
                GetCapabilitiesUseCase(FakeCapabilitiesRepository(emptyMap())),
            )
        val state = vm.state.value as SettingsUiState.Empty
        assertEquals(LOCAL_FAVOURITES_PRIVACY_NOTE, state.privacyNote)
    }

    @Test
    fun errorWhenCoverageFailsOffline() {
        val vm =
            SettingsViewModel(
                GetCoverageUseCase(
                    FakeCoverageRepository(
                        Result.failure(RepositoryException(AppError.Network("unreachable"))),
                    ),
                ),
                GetCapabilitiesUseCase(FakeCapabilitiesRepository(emptyMap())),
            )
        val state = vm.state.value as SettingsUiState.Error
        assertTrue(state.offline)
        assertEquals(LOCAL_FAVOURITES_PRIVACY_NOTE, state.privacyNote)
    }

    @Test
    fun looksSyntheticUsesApiFieldsOnly() {
        assertTrue(looksSynthetic("xx-aurora", "Aurora", "synthetic-unverified"))
        assertTrue(looksSynthetic("xx-aurora", "Aurora Isles (Synthetic)", "synthetic-unverified"))
        assertFalse(looksSynthetic("ie", "Ireland", "verify-before-publication")) // pragma: allowlist secret
    }

    private class FakeCoverageRepository(
        private val result: Result<CoverageSnapshot>,
    ) : CoverageRepository {
        override suspend fun fetchCoverage(): Result<CoverageSnapshot> = result
    }

    private class FakeCapabilitiesRepository(
        private val byRegion: Map<String, Result<CapabilitiesSnapshot>>,
    ) : CapabilitiesRepository {
        override suspend fun fetchCapabilities(regionId: String): Result<CapabilitiesSnapshot> =
            byRegion[regionId]
                ?: Result.failure(RepositoryException(AppError.NotFound("missing $regionId")))
    }
}
