package com.sethlen.voynelo.realtime // pragma: allowlist secret

/**
 * Viewport box in lat/lon order: minLat,minLon,maxLat,maxLon.
 * Spans larger than [MAX_SPAN_DEGREES] are rejected so queries stay bounded.
 */
data class GeoBbox(
    val minLat: Double,
    val minLon: Double,
    val maxLat: Double,
    val maxLon: Double,
) {
    fun contains(
        lat: Double,
        lon: Double,
    ): Boolean = lat in minLat..maxLat && lon in minLon..maxLon

    fun asQueryValue(): String = "$minLat,$minLon,$maxLat,$maxLon"

    companion object {
        const val MAX_SPAN_DEGREES = 5.0

        fun parse(raw: String?): GeoBbox {
            val value = raw?.trim().orEmpty()
            require(value.isNotEmpty()) { "bbox is required as minLat,minLon,maxLat,maxLon" }
            val parts = value.split(',')
            require(parts.size == 4) { "bbox must be minLat,minLon,maxLat,maxLon" }
            val numbers =
                parts.map { part ->
                    part.trim().toDoubleOrNull()
                        ?: throw IllegalArgumentException("bbox values must be numbers")
                }
            val minLat = numbers[0]
            val minLon = numbers[1]
            val maxLat = numbers[2]
            val maxLon = numbers[3]
            require(minLat.isFinite() && minLon.isFinite() && maxLat.isFinite() && maxLon.isFinite()) {
                "bbox values must be finite"
            }
            require(minLat in -90.0..90.0 && maxLat in -90.0..90.0) { "bbox latitude must be between -90 and 90" }
            require(minLon in -180.0..180.0 && maxLon in -180.0..180.0) { "bbox longitude must be between -180 and 180" }
            require(minLat <= maxLat) { "bbox minLat must be <= maxLat" }
            require(minLon <= maxLon) { "bbox minLon must be <= maxLon" }
            require(maxLat - minLat <= MAX_SPAN_DEGREES) { "bbox latitude span must be <= $MAX_SPAN_DEGREES degrees" }
            require(maxLon - minLon <= MAX_SPAN_DEGREES) { "bbox longitude span must be <= $MAX_SPAN_DEGREES degrees" }
            return GeoBbox(minLat, minLon, maxLat, maxLon)
        }
    }
}
