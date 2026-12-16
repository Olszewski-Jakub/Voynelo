package com.sethlen.voynelo.domain // pragma: allowlist secret

enum class FeedType {
    GTFS_SCHEDULE,
    GTFS_REALTIME,
    NETEX,
    SIRI,
    GBFS,
    CUSTOM,
    ;

    companion object {
        fun fromConfig(raw: String): FeedType =
            when (raw.lowercase()) {
                "gtfs-schedule", "gtfs_schedule", "gtfs" -> GTFS_SCHEDULE
                "gtfs-realtime", "gtfs_realtime", "gtfs-rt", "gtfsr" -> GTFS_REALTIME
                "netex" -> NETEX
                "siri" -> SIRI
                "gbfs" -> GBFS
                "custom" -> CUSTOM
                else -> error("Unsupported feed type '$raw'")
            }
    }
}
