package com.sethlen.voynelo.data.schedule // pragma: allowlist secret

/**
 * Fixed synthetic Aurora demo coordinates for nearby / planner entry points.
 * These are NOT device GPS and MUST NOT be presented as live user location.
 */
object DemoPins {
    data class Pin(
        val label: String,
        val lat: Double,
        val lon: Double,
        val note: String,
    )

    /** Synthetic College Green stop used by Aurora GTFS + OTP tiny graph. */
    val CollegeGreen =
        Pin(
            label = "Aurora College Green (synthetic)",
            lat = 53.34440,
            lon = -6.25970,
            note = "Fixed demo pin from synthetic Aurora pack — not live GPS.",
        )

    /** Synthetic Harbour terminal for journey planner destination. */
    val Harbour =
        Pin(
            label = "Aurora Harbour Terminal (synthetic)",
            lat = 53.34750,
            lon = -6.25000,
            note = "Fixed demo pin from synthetic Aurora pack — not live GPS.",
        )
}
