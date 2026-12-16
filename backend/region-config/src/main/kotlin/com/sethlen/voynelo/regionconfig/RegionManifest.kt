package com.sethlen.voynelo.regionconfig // pragma: allowlist secret

data class RegionManifest(
    val schemaVersion: Int,
    val region: RegionConfig,
    val providers: List<ProviderConfig>,
)

data class RegionConfig(
    val id: String,
    val countryCode: String,
    val name: String,
    val timeZone: String,
    val locales: List<String>,
    val currency: String,
    val coveragePolicy: String,
)

data class ProviderConfig(
    val id: String,
    val name: String,
    val documentation: String? = null,
    val catalogue: String? = null,
    val licenseStatus: String? = null,
    val enabled: Boolean = true,
    val attribution: String? = null,
    val feeds: List<FeedConfig> = emptyList(),
)

data class FeedConfig(
    val id: String,
    val type: String,
    val url: String? = null,
    val entityType: String? = null,
    val staticFeedRef: String? = null,
    val enabledInLiveMode: Boolean = false, // pragma: allowlist secret
    val proposedRefreshSeconds: Int? = null,
    val proposedMaxAgeSeconds: Int? = null,
    val overlaps: List<String> = emptyList(),
    val authentication: FeedAuthenticationConfig? = null,
    val capabilities: List<String> = emptyList(),
)

data class FeedAuthenticationConfig(
    val type: String,
    val secretEnv: String? = null,
    val header: String? = null,
)
