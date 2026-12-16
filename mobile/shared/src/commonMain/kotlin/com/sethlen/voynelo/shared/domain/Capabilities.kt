package com.sethlen.voynelo.shared.domain // pragma: allowlist secret

import kotlinx.serialization.Serializable

/**
 * Honest capability surface from GET /v1/capabilities?region=…
 * Region ids come from the caller / coverage API — not hardcoded here.
 */
@Serializable
data class CapabilitiesSnapshot(
    val region: String? = null,
    val implemented: List<String> = emptyList(),
    val planned: List<String> = emptyList(),
    val attributions: List<String> = emptyList(),
    val licenseStatuses: List<ProviderLicenseStatus> = emptyList(),
    val notes: List<String> = emptyList(),
)

@Serializable
data class ProviderLicenseStatus(
    val providerId: String,
    val licenseStatus: String,
    val liveFeedsVerified: Boolean = false, // pragma: allowlist secret
)
