package com.sethlen.voynelo.ingestion // pragma: allowlist secret

import java.time.LocalDate
import java.util.UUID

data class NearbyStopsResponse(
    val lat: Double,
    val lon: Double,
    val radiusM: Int,
    val stops: List<NearbyStop>,
)

data class NearbyStop(
    val id: String,
    val externalId: String,
    val name: String,
    val lat: Double?,
    val lon: Double?,
    val distanceM: Double,
    val providerId: String,
    val feedId: String,
)

data class SearchResponse(
    val query: String,
    val stops: List<SearchStopHit>,
    val routes: List<SearchRouteHit>,
)

data class SearchStopHit(
    val id: String,
    val name: String,
    val lat: Double?,
    val lon: Double?,
    val providerId: String,
    val feedId: String,
)

data class SearchRouteHit(
    val id: String,
    val shortName: String?,
    val longName: String?,
    val routeType: Int,
    val providerId: String,
    val feedId: String,
)

data class RouteDetailResponse(
    val id: String,
    val externalId: String,
    val shortName: String?,
    val longName: String?,
    val description: String?,
    val routeType: Int,
    val color: String?,
    val textColor: String?,
    val agencyId: String?,
    val providerId: String,
    val feedId: String,
    val snapshotId: UUID,
)

data class StopDeparturesResponse(
    val stopId: String,
    val stopName: String,
    val serviceDate: LocalDate,
    val timeZone: String,
    val freshness: String,
    val departures: List<ScheduledDeparture>,
)

data class ScheduledDeparture(
    val tripId: String,
    val routeId: String,
    val routeShortName: String?,
    val routeLongName: String?,
    val headsign: String?,
    val departureTime: String,
    val departureTimeSeconds: Int,
    val arrivalTime: String?,
    val arrivalTimeSeconds: Int?,
    val stopSequence: Int,
    val serviceId: String,
    val freshness: String = "SCHEDULED",
)
