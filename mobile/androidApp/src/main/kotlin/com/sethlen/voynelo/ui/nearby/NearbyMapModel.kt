package com.sethlen.voynelo.ui.nearby // pragma: allowlist secret

import com.sethlen.voynelo.data.FreshnessKind // pragma: allowlist secret
import com.sethlen.voynelo.data.parseFreshness // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.NearbyStop // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.VehiclePositionsResponse // pragma: allowlist secret
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class StopMarker(
    val id: String,
    val name: String,
    val lat: Double,
    val lon: Double,
    val distanceM: Double,
)

data class VehicleMarker(
    val entityId: String,
    val label: String,
    val lat: Double,
    val lon: Double,
    val routeId: String? = null,
    val routeShortName: String? = null,
    val tripId: String? = null,
)

data class MapBounds(
    val north: Double,
    val east: Double,
    val south: Double,
    val west: Double,
) {
    val isSinglePoint: Boolean get() = north == south && east == west
}

/** Stops are only drawn at coordinates the API published; rows without them stay list-only. */
fun nearbyStopMarkers(stops: List<NearbyStop>): List<StopMarker> =
    stops.mapNotNull { stop ->
        val lat = stop.lat
        val lon = stop.lon
        if (lat == null || lon == null || !isValidCoordinate(lat, lon)) {
            null
        } else {
            StopMarker(stop.id, stop.name, lat, lon, stop.distanceM)
        }
    }

sealed interface NearbyVehiclesState {
    data object NotRequested : NearbyVehiclesState

    data object Loading : NearbyVehiclesState

    data class Shown(
        val markers: List<VehicleMarker>,
        val feedLabel: String,
        val sourceTimestamp: String?,
    ) : NearbyVehiclesState

    /** Feed answered but nothing qualifies for a marker; [reason] is shown verbatim. */
    data class Withheld(
        val reason: String,
    ) : NearbyVehiclesState

    data class Unavailable(
        val offline: Boolean,
    ) : NearbyVehiclesState
}

/**
 * Vehicle markers require an operator-reported (LIVE_OPERATOR) position with finite,
 * in-range coordinates inside the nearby radius. Stale, unknown, predicted or
 * cancelled rows never produce a marker.
 */
fun nearbyVehiclesState(
    response: VehiclePositionsResponse,
    feedLabel: String,
    centerLat: Double,
    centerLon: Double,
    radiusM: Int,
    viewport: VisibleVehicleBounds? = null,
): NearbyVehiclesState {
    if (parseFreshness(response.freshness) == FreshnessKind.STALE) {
        return NearbyVehiclesState.Withheld("Vehicle feed is stale — markers withheld.")
    }
    val markers =
        response.vehicles
            .filter { vehicle ->
                isValidCoordinate(vehicle.lat, vehicle.lon) &&
                    parseFreshness(vehicle.freshness) == FreshnessKind.LIVE_OPERATOR &&
                    if (viewport != null) {
                        viewport.contains(vehicle.lat, vehicle.lon)
                    } else {
                        distanceMetres(centerLat, centerLon, vehicle.lat, vehicle.lon) <= radiusM
                    }
            }.map { vehicle ->
                VehicleMarker(
                    entityId = vehicle.entityId,
                    label = vehicle.vehicleLabel ?: vehicle.vehicleId ?: vehicle.entityId,
                    lat = vehicle.lat,
                    lon = vehicle.lon,
                    routeId = vehicle.routeId,
                    routeShortName = vehicle.routeShortName,
                    tripId = vehicle.tripId,
                )
            }
    return if (markers.isEmpty()) {
        val emptyReason =
            if (viewport != null) {
                "No fresh vehicle GPS in the visible map area — no vehicle markers shown."
            } else {
                "No fresh vehicle GPS within $radiusM m — no vehicle markers shown."
            }
        NearbyVehiclesState.Withheld(emptyReason)
    } else {
        NearbyVehiclesState.Shown(markers, feedLabel, response.sourceTimestamp)
    }
}

data class VisibleVehicleBounds(
    val minLat: Double,
    val minLon: Double,
    val maxLat: Double,
    val maxLon: Double,
) {
    fun contains(
        lat: Double,
        lon: Double,
    ): Boolean = lat in minLat..maxLat && lon in minLon..maxLon
}

fun filterVehicleMarkers(
    markers: List<VehicleMarker>,
    routeId: String?,
): List<VehicleMarker> {
    val selected = routeId?.trim().orEmpty()
    if (selected.isEmpty()) return markers
    return markers.filter { marker -> routeIdMatches(marker.routeId, selected) }
}

fun filterVehiclePositions(
    vehicles: List<com.sethlen.voynelo.shared.domain.VehiclePosition>, // pragma: allowlist secret
    routeId: String?,
): List<com.sethlen.voynelo.shared.domain.VehiclePosition> { // pragma: allowlist secret
    val selected = routeId?.trim().orEmpty()
    if (selected.isEmpty()) return vehicles
    return vehicles.filter { vehicle -> routeIdMatches(vehicle.routeId, selected) }
}

internal fun routeIdMatches(
    routeId: String?,
    selected: String,
): Boolean {
    val markerRoute = routeId?.trim().orEmpty()
    return markerRoute.isNotEmpty() &&
        (markerRoute == selected || markerRoute.endsWith(selected) || selected.endsWith(markerRoute))
}

fun mapBounds(points: List<Pair<Double, Double>>): MapBounds? {
    val valid = points.filter { (lat, lon) -> isValidCoordinate(lat, lon) }
    if (valid.isEmpty()) return null
    return MapBounds(
        north = valid.maxOf { it.first },
        east = valid.maxOf { it.second },
        south = valid.minOf { it.first },
        west = valid.minOf { it.second },
    )
}

internal fun isValidCoordinate(
    lat: Double,
    lon: Double,
): Boolean = lat.isFinite() && lon.isFinite() && lat in -90.0..90.0 && lon in -180.0..180.0

internal fun distanceMetres(
    lat1: Double,
    lon1: Double,
    lat2: Double,
    lon2: Double,
): Double {
    val earthRadiusM = 6_371_008.8
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a =
        sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
    return 2 * earthRadiusM * asin(sqrt(a))
}
