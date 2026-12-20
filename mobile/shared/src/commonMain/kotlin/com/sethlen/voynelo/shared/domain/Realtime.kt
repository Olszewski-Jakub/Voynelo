package com.sethlen.voynelo.shared.domain // pragma: allowlist secret

import kotlinx.serialization.Serializable

/**
 * Vehicle positions from GET /v1/vehicles/{providerId}/{feedId}.
 * Only markers with GPS coordinates are returned by the API; clients must never invent lat/lon.
 */
@Serializable
data class VehiclePositionsResponse(
    val providerId: String,
    val feedId: String,
    val freshness: String,
    /** ISO-8601 instant string when present. */
    val sourceTimestamp: String? = null,
    val receivedAt: String? = null,
    val vehicles: List<VehiclePosition> = emptyList(),
    val notes: List<String> = emptyList(),
)

@Serializable
data class VehiclePosition(
    val entityId: String,
    val tripId: String? = null,
    val routeId: String? = null,
    val vehicleId: String? = null,
    val vehicleLabel: String? = null,
    val lat: Double,
    val lon: Double,
    val bearing: Float? = null,
    val currentStopSequence: Int? = null,
    val stopId: String? = null,
    val currentStatus: String? = null,
    val freshness: String,
    val sourceTimestamp: String? = null,
    val routeShortName: String? = null,
    val routeLongName: String? = null,
    val mode: String? = null,
    val headsign: String? = null,
    val timeZone: String? = null,
    val provenance: String? = null,
    val color: String? = null,
    val textColor: String? = null,
    val tripShortName: String? = null,
    val agencyName: String? = null,
    val agencyUrl: String? = null,
    val agencyLang: String? = null,
)

/**
 * Service alerts (disruptions capability) from GET /v1/alerts/{providerId}/{feedId}.
 * OpenAPI names the path `/v1/alerts`; registry capability flag is `disruptions`.
 */
@Serializable
data class ServiceAlertsResponse(
    val providerId: String,
    val feedId: String,
    val freshness: String,
    val sourceTimestamp: String? = null,
    val receivedAt: String? = null,
    val alerts: List<ServiceAlert> = emptyList(),
    val notes: List<String> = emptyList(),
)

@Serializable
data class ServiceAlert(
    val entityId: String,
    val cause: String? = null,
    val effect: String? = null,
    val headerText: String? = null,
    val descriptionText: String? = null,
    val routeIds: List<String> = emptyList(),
    val stopIds: List<String> = emptyList(),
    val activeStart: String? = null,
    val activeEnd: String? = null,
    val freshness: String,
    val sourceTimestamp: String? = null,
    val receivedAt: String? = null,
    val provenance: String? = null,
    val informedRoutes: List<AlertInformedRoute> = emptyList(),
    val informedStops: List<AlertInformedStop> = emptyList(),
)

@Serializable
data class AlertInformedRoute(
    val id: String,
    val shortName: String? = null,
    val longName: String? = null,
    val mode: String? = null,
    val color: String? = null,
    val textColor: String? = null,
    val agencyName: String? = null,
    val agencyUrl: String? = null,
    val agencyLang: String? = null,
    val externalId: String? = null,
)

@Serializable
data class AlertInformedStop(
    val id: String,
    val name: String? = null,
    val stopCode: String? = null,
    val translatedStopName: String? = null,
    val externalId: String? = null,
)

/** Published short names when present. An unmatched route keeps its published id and does not invent a name. */
fun ServiceAlert.routeDisplayLabels(): List<String> =
    if (informedRoutes.isNotEmpty()) {
        informedRoutes.map { route -> route.shortName?.trim()?.takeIf { it.isNotEmpty() } ?: route.id }
    } else {
        routeIds
    }

/** Published stop names when present. An unmatched stop keeps its published id and does not invent a name. */
fun ServiceAlert.stopDisplayLabels(): List<String> =
    if (informedStops.isNotEmpty()) {
        informedStops.map { stop ->
            val name = stop.name?.trim()?.takeIf { it.isNotEmpty() } ?: stop.id
            val code = stop.stopCode?.trim()?.takeIf { it.isNotEmpty() }
            val labelled = if (code == null) name else "$name ($code)"
            val translated = stop.translatedStopName?.trim()?.takeIf { it.isNotEmpty() && it != name }
            if (translated == null) labelled else "$labelled · $translated"
        }
    } else {
        stopIds
    }

@Serializable
data class RealtimeFeedSummary(
    val providerId: String,
    val feedId: String,
    val freshness: String,
    val sourceTimestamp: String? = null,
    val receivedAt: String? = null,
)

/** Viewport vehicles from GET /v1/vehicles?bbox=minLat,minLon,maxLat,maxLon. */
@Serializable
data class BboxVehiclePositionsResponse(
    val bbox: String,
    val freshness: String,
    val vehicles: List<BboxVehiclePosition> = emptyList(),
    val feeds: List<RealtimeFeedSummary> = emptyList(),
    val truncated: Boolean = false, // pragma: allowlist secret
    val notes: List<String> = emptyList(),
)

@Serializable
data class BboxVehiclePosition(
    val providerId: String,
    val feedId: String,
    val entityId: String,
    val tripId: String? = null,
    val routeId: String? = null,
    val vehicleId: String? = null,
    val vehicleLabel: String? = null,
    val lat: Double,
    val lon: Double,
    val bearing: Float? = null,
    val currentStopSequence: Int? = null,
    val stopId: String? = null,
    val currentStatus: String? = null,
    val freshness: String,
    val sourceTimestamp: String? = null,
    val routeShortName: String? = null,
    val routeLongName: String? = null,
    val mode: String? = null,
    val headsign: String? = null,
    val timeZone: String? = null,
    val provenance: String? = null,
    val color: String? = null,
    val textColor: String? = null,
    val tripShortName: String? = null,
    val agencyName: String? = null,
    val agencyUrl: String? = null,
    val agencyLang: String? = null,
) {
    fun toVehiclePosition(): VehiclePosition =
        VehiclePosition(
            entityId = entityId,
            tripId = tripId,
            routeId = routeId,
            vehicleId = vehicleId,
            vehicleLabel = vehicleLabel,
            lat = lat,
            lon = lon,
            bearing = bearing,
            currentStopSequence = currentStopSequence,
            stopId = stopId,
            currentStatus = currentStatus,
            freshness = freshness,
            sourceTimestamp = sourceTimestamp,
            routeShortName = routeShortName,
            routeLongName = routeLongName,
            mode = mode,
            headsign = headsign,
            timeZone = timeZone,
            provenance = provenance,
            color = color,
            textColor = textColor,
            tripShortName = tripShortName,
            agencyName = agencyName,
            agencyUrl = agencyUrl,
            agencyLang = agencyLang,
        )
}

/** Disruptions from GET /v1/disruptions. Empty UNKNOWN with no loaded feed is unavailable, not all-clear. */
@Serializable
data class DisruptionsResponse(
    val freshness: String,
    val alerts: List<DisruptionAlert> = emptyList(),
    val feeds: List<RealtimeFeedSummary> = emptyList(),
    val truncated: Boolean = false, // pragma: allowlist secret
    val notes: List<String> = emptyList(),
)

@Serializable
data class DisruptionAlert(
    val providerId: String,
    val feedId: String,
    val entityId: String,
    val cause: String? = null,
    val effect: String? = null,
    val headerText: String? = null,
    val descriptionText: String? = null,
    val routeIds: List<String> = emptyList(),
    val stopIds: List<String> = emptyList(),
    val activeStart: String? = null,
    val activeEnd: String? = null,
    val freshness: String,
    val sourceTimestamp: String? = null,
    val receivedAt: String? = null,
    val provenance: String? = null,
    val informedRoutes: List<AlertInformedRoute> = emptyList(),
    val informedStops: List<AlertInformedStop> = emptyList(),
) {
    fun toServiceAlert(): ServiceAlert =
        ServiceAlert(
            entityId = entityId,
            cause = cause,
            effect = effect,
            headerText = headerText,
            descriptionText = descriptionText,
            routeIds = routeIds,
            stopIds = stopIds,
            activeStart = activeStart,
            activeEnd = activeEnd,
            freshness = freshness,
            sourceTimestamp = sourceTimestamp,
            receivedAt = receivedAt,
            provenance = provenance,
            informedRoutes = informedRoutes,
            informedStops = informedStops,
        )
}

object ViewportBbox {
    fun around(
        lat: Double,
        lon: Double,
        radiusM: Int,
    ): String {
        val safeRadius = radiusM.coerceIn(1, 50_000)
        val latDelta = safeRadius / 111_320.0
        val lonScale = kotlin.math.cos(lat * kotlin.math.PI / 180.0).coerceAtLeast(0.01)
        val lonDelta = safeRadius / (111_320.0 * lonScale)
        val minLat = (lat - latDelta).coerceIn(-90.0, 90.0)
        val maxLat = (lat + latDelta).coerceIn(-90.0, 90.0)
        val minLon = (lon - lonDelta).coerceIn(-180.0, 180.0)
        val maxLon = (lon + lonDelta).coerceIn(-180.0, 180.0)
        return "$minLat,$minLon,$maxLat,$maxLon"
    }

    /**
     * Spec bbox order from a visible map region. Null when the region is invalid
     * or wider than the API span cap; callers must not invent a smaller box.
     */
    fun fromVisibleRegion(
        minLat: Double,
        minLon: Double,
        maxLat: Double,
        maxLon: Double,
    ): String? {
        if (!minLat.isFinite() || !minLon.isFinite() || !maxLat.isFinite() || !maxLon.isFinite()) {
            return null
        }
        if (minLat !in -90.0..90.0 || maxLat !in -90.0..90.0) return null
        if (minLon !in -180.0..180.0 || maxLon !in -180.0..180.0) return null
        if (minLat > maxLat || minLon > maxLon) return null
        if (maxLat - minLat > MAX_SPAN_DEGREES || maxLon - minLon > MAX_SPAN_DEGREES) return null
        return "$minLat,$minLon,$maxLat,$maxLon"
    }

    const val MAX_SPAN_DEGREES = 5.0
}

/**
 * Filter-chip label for a vehicle route. A single published short name wins.
 * Missing or conflicting short names fall back to the route id tail and do not invent a name.
 */
fun publishedRouteFilterLabel(
    routeId: String,
    shortNames: List<String?>,
): String {
    val published =
        shortNames.mapNotNull { it?.trim()?.takeIf { name -> name.isNotEmpty() } }.distinct()
    if (published.size == 1) {
        return published.single()
    }
    val tail = routeId.substringAfterLast('/').substringAfterLast(':')
    return tail.ifBlank { routeId }
}
