package com.sethlen.voynelo.shared.domain // pragma: allowlist secret

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * JSON envelopes for iOS schedule facades. Expose [ScheduleDataSource] provenance so SwiftUI
 * can render CACHE/STALE banners without inventing freshness or GPS.
 */
@Serializable
data class NearbyScheduleFetchDto(
    val source: String,
    val fetchedAtEpochMs: Long,
    val data: NearbyStopsResponse,
)

@Serializable
data class DeparturesScheduleFetchDto(
    val source: String,
    val fetchedAtEpochMs: Long,
    val data: StopDeparturesResponse,
)

@Serializable
data class SearchScheduleFetchDto(
    val source: String,
    val fetchedAtEpochMs: Long,
    val data: SearchResponse,
)

@Serializable
data class TripDetailScheduleFetchDto(
    val source: String,
    val fetchedAtEpochMs: Long,
    val data: TripDetail,
)

@Serializable
data class StopDetailScheduleFetchDto(
    val source: String,
    val fetchedAtEpochMs: Long,
    val data: StopDetail,
)

@Serializable
data class RouteDetailScheduleFetchDto(
    val source: String,
    val fetchedAtEpochMs: Long,
    val data: RouteDetail,
)

@Serializable
data class RouteDeparturesScheduleFetchDto(
    val source: String,
    val fetchedAtEpochMs: Long,
    val data: RouteDeparturesResponse,
)

object ScheduleFetchJson {
    val json: Json =
        Json {
            encodeDefaults = true
            ignoreUnknownKeys = true
        }

    fun encodeNearby(fetch: ScheduleFetch<NearbyStopsResponse>): String =
        json.encodeToString(
            NearbyScheduleFetchDto.serializer(),
            NearbyScheduleFetchDto(
                source = fetch.source.name,
                fetchedAtEpochMs = fetch.fetchedAtEpochMs,
                data = fetch.data,
            ),
        )

    fun encodeDepartures(fetch: ScheduleFetch<StopDeparturesResponse>): String =
        json.encodeToString(
            DeparturesScheduleFetchDto.serializer(),
            DeparturesScheduleFetchDto(
                source = fetch.source.name,
                fetchedAtEpochMs = fetch.fetchedAtEpochMs,
                data = fetch.data,
            ),
        )

    fun encodeTripDetail(fetch: ScheduleFetch<TripDetail>): String =
        json.encodeToString(
            TripDetailScheduleFetchDto.serializer(),
            TripDetailScheduleFetchDto(
                source = fetch.source.name,
                fetchedAtEpochMs = fetch.fetchedAtEpochMs,
                data = fetch.data,
            ),
        )

    fun encodeSearch(fetch: ScheduleFetch<SearchResponse>): String =
        json.encodeToString(
            SearchScheduleFetchDto.serializer(),
            SearchScheduleFetchDto(
                source = fetch.source.name,
                fetchedAtEpochMs = fetch.fetchedAtEpochMs,
                data = fetch.data,
            ),
        )

    fun encodeStopDetail(fetch: ScheduleFetch<StopDetail>): String =
        json.encodeToString(
            StopDetailScheduleFetchDto.serializer(),
            StopDetailScheduleFetchDto(
                source = fetch.source.name,
                fetchedAtEpochMs = fetch.fetchedAtEpochMs,
                data = fetch.data,
            ),
        )

    fun encodeRouteDetail(fetch: ScheduleFetch<RouteDetail>): String =
        json.encodeToString(
            RouteDetailScheduleFetchDto.serializer(),
            RouteDetailScheduleFetchDto(
                source = fetch.source.name,
                fetchedAtEpochMs = fetch.fetchedAtEpochMs,
                data = fetch.data,
            ),
        )

    fun encodeRouteDepartures(fetch: ScheduleFetch<RouteDeparturesResponse>): String =
        json.encodeToString(
            RouteDeparturesScheduleFetchDto.serializer(),
            RouteDeparturesScheduleFetchDto(
                source = fetch.source.name,
                fetchedAtEpochMs = fetch.fetchedAtEpochMs,
                data = fetch.data,
            ),
        )
}
