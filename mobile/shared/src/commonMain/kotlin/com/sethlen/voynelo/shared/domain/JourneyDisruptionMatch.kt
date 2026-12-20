package com.sethlen.voynelo.shared.domain // pragma: allowlist secret

/**
 * Matches loaded service alerts to a planned itinerary.
 * OTP graph ids and canonical alert ids often differ, so a match uses the
 * trailing local GTFS id. Missing ids never invent a match.
 */
object JourneyDisruptionMatch {
    fun localGtfsId(raw: String?): String? {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return null
        val afterSlash = trimmed.substringAfterLast('/')
        val local = afterSlash.substringAfterLast(':')
        return local.takeIf { it.isNotBlank() }
    }

    fun matchingAlerts(
        alerts: List<ServiceAlert>,
        legs: List<JourneyLeg>,
        extraStopIds: Collection<String> = emptyList(),
    ): List<ServiceAlert> {
        val routeLocals =
            legs.mapNotNull { localGtfsId(it.routeId) }.toSet()
        val stopLocals =
            (
                legs.flatMap { listOf(it.fromStopId, it.toStopId) } + extraStopIds
            ).mapNotNull(::localGtfsId).toSet()
        if (routeLocals.isEmpty() && stopLocals.isEmpty()) {
            return emptyList()
        }
        return alerts.filter { alert ->
            alert.routeIds.any { localGtfsId(it) in routeLocals } ||
                alert.stopIds.any { localGtfsId(it) in stopLocals }
        }
    }
}
