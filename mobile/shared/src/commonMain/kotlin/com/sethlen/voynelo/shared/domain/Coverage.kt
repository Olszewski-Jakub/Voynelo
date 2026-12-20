package com.sethlen.voynelo.shared.domain // pragma: allowlist secret

import kotlinx.serialization.Serializable

@Serializable
data class CoverageSnapshot(
    val regions: List<CoverageRegion> = emptyList(),
    val notes: List<String> = emptyList(),
    val publishedSchedules: List<PublishedScheduleFeed> = emptyList(),
)

@Serializable
data class PublishedScheduleFeed(
    val providerId: String,
    val feedId: String,
    val publisherName: String,
    val publisherUrl: String? = null,
    val feedVersion: String? = null,
    val feedLang: String? = null,
    val feedStartDate: String? = null,
    val feedEndDate: String? = null,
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
    val attributions: List<String> = emptyList(),
    val providers: List<CoverageProvider> = emptyList(),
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
