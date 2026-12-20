package com.sethlen.voynelo.data.schedule // pragma: allowlist secret

/**
 * Fixed demo coordinates for nearby / planner entry points.
 * These are NOT device GPS and MUST NOT be presented as live user location.
 * Nearby labels follow the published providers returned for the query.
 */
object DemoPins {
    data class Pin(
        val label: String,
        val lat: Double,
        val lon: Double,
        val note: String,
        val stopId: String? = null,
        val providerId: String? = null,
    )

    /** College Green canvas used by the default demo pack and Dublin nearby queries. */
    val CollegeGreen =
        Pin(
            label = "College Green (demo origin)",
            lat = 53.34440,
            lon = -6.25970,
            note = "Fixed demo pin — not live GPS.",
            stopId = "xx-aurora.transit/schedules/aurora:college-green",
            providerId = "xx-aurora.transit",
        )

    /** Harbour canvas for journey planner destination presets. */
    val Harbour =
        Pin(
            label = "Harbour Terminal (demo pin)",
            lat = 53.34750,
            lon = -6.25000,
            note = "Fixed demo pin — not live GPS.",
            stopId = "xx-aurora.transit/schedules/aurora:harbour",
            providerId = "xx-aurora.transit",
        )
}
