package com.sethlen.voynelo.data.map // pragma: allowlist secret

import com.sethlen.voynelo.BuildConfig // pragma: allowlist secret

/**
 * Base-map style configuration. Values come from BuildConfig (Gradle properties
 * `mapStyleUrlLight`, `mapStyleUrlDark`, `mapAttribution`) so a region or
 * deployment can swap tile hosts without touching UI code.
 *
 * Only HTTPS style URLs are accepted; anything else disables the map rather than
 * loading from an untrusted or cleartext host.
 */
data class MapStyleConfig(
    val lightStyleUrl: String,
    val darkStyleUrl: String,
    val attribution: String,
) {
    fun styleUrl(dark: Boolean): String = if (dark) darkStyleUrl else lightStyleUrl

    companion object {
        fun fromBuildConfig(): MapStyleConfig? =
            validated(
                lightStyleUrl = BuildConfig.MAP_STYLE_URL_LIGHT,
                darkStyleUrl = BuildConfig.MAP_STYLE_URL_DARK,
                attribution = BuildConfig.MAP_ATTRIBUTION,
            )

        fun validated(
            lightStyleUrl: String,
            darkStyleUrl: String,
            attribution: String,
        ): MapStyleConfig? {
            if (!isTrustedStyleUrl(lightStyleUrl) || !isTrustedStyleUrl(darkStyleUrl)) return null
            if (attribution.isBlank()) return null
            return MapStyleConfig(lightStyleUrl, darkStyleUrl, attribution.trim())
        }

        private fun isTrustedStyleUrl(url: String): Boolean {
            val trimmed = url.trim()
            if (!trimmed.startsWith("https://")) return false // pragma: allowlist secret
            val authority = trimmed.removePrefix("https://").substringBefore('/')
            if ('@' in authority) return false // pragma: allowlist secret
            return authority.substringBefore(':').isNotEmpty()
        }
    }
}
