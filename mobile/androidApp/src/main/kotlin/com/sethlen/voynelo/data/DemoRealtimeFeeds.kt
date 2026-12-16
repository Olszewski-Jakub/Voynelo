package com.sethlen.voynelo.data // pragma: allowlist secret

/**
 * Android demo wiring for synthetic Aurora realtime feeds.
 *
 * Lives in the app module (not SharedSdk) so reusable modules stay free of
 * region/provider hardcoding. Live NTA is never enabled here.
 */
object DemoRealtimeFeeds {
    data class FeedRef(
        val providerId: String,
        val feedId: String,
        val label: String,
        val note: String,
    )

    val vehicles =
        FeedRef(
            providerId = "xx-aurora.transit",
            feedId = "vehicle-positions",
            label = "Aurora vehicles (synthetic)",
            note =
                "SYNTHETIC / DEMO GTFS-RT vehicle-positions for xx-aurora only. " +
                    "Not live Ireland coverage. Markers require real GPS from the API — never invented.",
        )

    val alerts =
        FeedRef(
            providerId = "xx-aurora.transit",
            feedId = "service-alerts",
            label = "Aurora alerts (synthetic)",
            note =
                "SYNTHETIC / DEMO GTFS-RT service-alerts for xx-aurora only. " +
                    "Not live Ireland coverage. Disruptions capability uses demo protobuf only.", // pragma: allowlist secret
        )
}
