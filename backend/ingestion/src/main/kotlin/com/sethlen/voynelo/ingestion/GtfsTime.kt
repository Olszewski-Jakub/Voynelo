package com.sethlen.voynelo.ingestion // pragma: allowlist secret

/**
 * GTFS times are HH:MM:SS where HH may exceed 23 (service-day overflow past midnight).
 */
object GtfsTime {
    private val PATTERN = Regex("^(\\d{1,2}):([0-5]\\d):([0-5]\\d)$")

    fun parseToSeconds(value: String?): Int? {
        if (value.isNullOrBlank()) return null
        val match =
            PATTERN.matchEntire(value.trim())
                ?: throw IllegalArgumentException("Invalid GTFS time '$value'")
        val hours = match.groupValues[1].toInt()
        val minutes = match.groupValues[2].toInt()
        val seconds = match.groupValues[3].toInt()
        return hours * 3600 + minutes * 60 + seconds
    }

    fun formatSeconds(totalSeconds: Int): String {
        require(totalSeconds >= 0) { "GTFS time seconds must be non-negative" }
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return "%02d:%02d:%02d".format(hours, minutes, seconds)
    }
}
