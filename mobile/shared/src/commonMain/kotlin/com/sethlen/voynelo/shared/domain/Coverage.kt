package com.sethlen.voynelo.shared.domain // pragma: allowlist secret

import kotlinx.serialization.Serializable

@Serializable
data class CoverageSnapshot(
    val regions: List<CoverageRegion> = emptyList(),
    val notes: List<String> = emptyList(),
)

@Serializable
data class CoverageRegion(
    val id: String,
    val countryCode: String,
    val name: String,
    val timeZone: String,
    val locales: List<String> = emptyList(),
    val currency: String,
    val coveragePolicy: String,
    val providers: List<CoverageProvider> = emptyList(),
    val attributions: List<String> = emptyList(),
)

@Serializable
data class CoverageProvider(
    val id: String,
    val name: String,
    val enabled: Boolean,
    val attribution: String? = null,
    val licenseStatus: String? = null,
    val liveFeedsVerified: Boolean = false, // pragma: allowlist secret
    val feedCount: Int = 0,
    val livePollingEnabledFeeds: Int = 0,
)
