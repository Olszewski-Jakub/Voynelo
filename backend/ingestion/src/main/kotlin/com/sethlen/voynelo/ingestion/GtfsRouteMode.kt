package com.sethlen.voynelo.ingestion // pragma: allowlist secret

/**
 * Maps a published GTFS route_type to a stable mode name.
 * Unknown types stay null; the API never invents a mode such as DART from a rail type.
 */
object GtfsRouteMode {
    fun of(routeType: Int): String? =
        when (routeType) {
            0 -> "TRAM"
            1 -> "SUBWAY"
            2 -> "RAIL"
            3 -> "BUS"
            4 -> "FERRY"
            5 -> "CABLE_TRAM"
            6 -> "AERIAL_LIFT"
            7 -> "FUNICULAR"
            11 -> "TROLLEYBUS"
            12 -> "MONORAIL"
            in 100..199 -> "RAIL"
            in 200..299 -> "COACH"
            in 400..499 -> "SUBWAY"
            in 700..799 -> "BUS"
            in 900..999 -> "TRAM"
            in 1000..1099 -> "FERRY"
            in 1200..1299 -> "FERRY"
            else -> null
        }
}
