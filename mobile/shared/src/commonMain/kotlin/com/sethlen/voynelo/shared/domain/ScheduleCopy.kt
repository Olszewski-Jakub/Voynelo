package com.sethlen.voynelo.shared.domain // pragma: allowlist secret

/**
 * User-facing schedule phrases. Defaults stay English so shared tests remain
 * deterministic; platform UI supplies catalog strings for language-ready screens.
 */
data class ScheduleCopy(
    val noRemainingDeparture: String = "No remaining departure reported",
    val due: String = "due",
    val inOneMinute: String = "in 1 min",
    val inMinutes: (Int) -> String = { count -> "in $count min" },
    val cancelledWord: String = "cancelled",
    val cancelledStatus: String = "CANCELLED",
    val freshnessScheduled: String = "Scheduled",
    val freshnessLiveOperator: String = "Live (operator)",
    val freshnessPredicted: String = "Predicted",
    val freshnessStale: String = "Stale",
    val freshnessUnknown: String = "Unknown",
    val freshnessCancelled: String = "Cancelled",
    val cancelledScheduled: (String) -> String = { time -> "Cancelled · scheduled $time" },
    val scheduled: (String) -> String = { time -> "scheduled $time" },
    val delayOneMinute: String = "1 min",
    val delayMinutes: (Int) -> String = { count -> "$count min" },
    val delayMinutesSeconds: (Int, Int) -> String = { minutes, seconds -> "$minutes min ${seconds}s" },
    val delaySeconds: (Int) -> String = { seconds -> "${seconds}s" },
    val planned: (String) -> String = { instant -> "Planned $instant" },
    val estimated: (String) -> String = { instant -> "Estimated $instant" },
    val plannedEstimated: (String, String) -> String = { planned, estimated ->
        "Planned $planned · estimated $estimated"
    },
    val platform: (String) -> String = { code -> "Platform $code" },
    val stopCode: (String) -> String = { code -> "Stop code: $code" },
    val stopHeadsign: (String) -> String = { value -> "Stop headsign: $value" },
    val blockId: (String) -> String = { value -> "Block $value" },
    val timepointApproximate: String = "Approximate time",
    val wheelchairAccessible: String = "Wheelchair accessible",
    val wheelchairNotAccessible: String = "Not wheelchair accessible",
    val bikesAllowed: String = "Bikes allowed",
    val bikesNotAllowed: String = "Bikes not allowed",
    val serviceAdded: String = "Added by calendar exception",
    val serviceRemoved: String = "Removed by calendar exception",
    val pickupNone: String = "No pickup",
    val pickupPhone: String = "Pickup by phone",
    val pickupCoordinate: String = "Coordinate pickup with driver",
    val dropOffNone: String = "No drop-off",
    val dropOffPhone: String = "Drop-off by phone",
    val dropOffCoordinate: String = "Coordinate drop-off with driver",
    val provenance: (String) -> String = { token -> "Source $token" },
    val cacheUnavailable: String = "Cache timestamp unavailable",
    val cacheFetched: (String, String) -> String = { formatted, zone ->
        "Cached departures fetched at $formatted $zone"
    },
)
