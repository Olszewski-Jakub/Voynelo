package com.sethlen.voynelo.data.map // pragma: allowlist secret

import com.sethlen.voynelo.BuildConfig // pragma: allowlist secret

/**
 * Google Maps readiness for the Nearby basemap.
 *
 * A non-blank Maps API key enables the map surface. Without a key the UI keeps
 * the list/search path and shows an honest empty state — never a fabricated map.
 * Attribution is always available for Settings / the map chrome strip.
 */
data class MapStyleConfig(
    val mapsApiKeyPresent: Boolean,
    val attribution: String,
) {
    companion object {
        fun fromBuildConfig(): MapStyleConfig? =
            validated(
                mapsApiKey = BuildConfig.MAPS_API_KEY,
                attribution = BuildConfig.MAP_ATTRIBUTION,
            )

        fun validated(
            mapsApiKey: String,
            attribution: String,
        ): MapStyleConfig? {
            if (attribution.isBlank()) return null
            return MapStyleConfig(
                mapsApiKeyPresent = mapsApiKey.trim().isNotEmpty(),
                attribution = attribution.trim(),
            )
        }
    }
}
