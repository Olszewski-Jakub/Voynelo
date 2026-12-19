package com.sethlen.voynelo.shared.data.local // pragma: allowlist secret

import com.sethlen.voynelo.shared.domain.DeparturesQuery // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.NearbyQuery // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.NearbyStopsResponse // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ScheduleDataSource // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ScheduleFetch // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.SearchResponse // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.RouteDeparturesResponse // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.RouteDetail // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.StopDeparturesResponse // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.StopDetail // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.TripDetail // pragma: allowlist secret
import kotlinx.serialization.json.Json

class RoomScheduleCache(
    private val dao: ScheduleCacheDao,
    private val json: Json = Json { ignoreUnknownKeys = true },
) : ScheduleCache {
    override suspend fun getNearby(query: NearbyQuery): ScheduleFetch<NearbyStopsResponse>? {
        val row = dao.getNearby(nearbyKey(query)) ?: return null
        val payload = json.decodeFromString(NearbyStopsResponse.serializer(), row.payloadJson)
        return ScheduleFetch(payload, ScheduleDataSource.CACHE, row.fetchedAtEpochMs)
    }

    override suspend fun putNearby(
        query: NearbyQuery,
        response: NearbyStopsResponse,
        fetchedAtEpochMs: Long,
    ) {
        dao.putNearby(
            CachedNearbyEntity(
                queryKey = nearbyKey(query),
                payloadJson = json.encodeToString(NearbyStopsResponse.serializer(), response),
                fetchedAtEpochMs = fetchedAtEpochMs,
            ),
        )
    }

    override suspend fun getDepartures(query: DeparturesQuery): ScheduleFetch<StopDeparturesResponse>? {
        val row = dao.getDepartures(query.cacheKey) ?: return null
        val payload = json.decodeFromString(StopDeparturesResponse.serializer(), row.payloadJson)
        return ScheduleFetch(payload, ScheduleDataSource.CACHE, row.fetchedAtEpochMs)
    }

    override suspend fun putDepartures(
        query: DeparturesQuery,
        response: StopDeparturesResponse,
        fetchedAtEpochMs: Long,
    ) {
        dao.putDepartures(
            CachedDeparturesEntity(
                queryKey = query.cacheKey,
                payloadJson = json.encodeToString(StopDeparturesResponse.serializer(), response),
                fetchedAtEpochMs = fetchedAtEpochMs,
            ),
        )
    }

    override suspend fun getSearch(cacheKey: String): ScheduleFetch<SearchResponse>? {
        val row = dao.getDepartures(cacheKey) ?: return null
        val payload = json.decodeFromString(SearchResponse.serializer(), row.payloadJson)
        return ScheduleFetch(payload, ScheduleDataSource.CACHE, row.fetchedAtEpochMs)
    }

    override suspend fun putSearch(
        cacheKey: String,
        response: SearchResponse,
        fetchedAtEpochMs: Long,
    ) {
        dao.putDepartures(
            CachedDeparturesEntity(
                queryKey = cacheKey,
                payloadJson = json.encodeToString(SearchResponse.serializer(), response),
                fetchedAtEpochMs = fetchedAtEpochMs,
            ),
        )
    }

    override suspend fun getTripDetail(cacheKey: String): ScheduleFetch<TripDetail>? {
        val row = dao.getDepartures(cacheKey) ?: return null
        val payload = json.decodeFromString(TripDetail.serializer(), row.payloadJson)
        return ScheduleFetch(payload, ScheduleDataSource.CACHE, row.fetchedAtEpochMs)
    }

    override suspend fun putTripDetail(
        cacheKey: String,
        response: TripDetail,
        fetchedAtEpochMs: Long,
    ) {
        dao.putDepartures(
            CachedDeparturesEntity(
                queryKey = cacheKey,
                payloadJson = json.encodeToString(TripDetail.serializer(), response),
                fetchedAtEpochMs = fetchedAtEpochMs,
            ),
        )
    }

    override suspend fun getStopDetail(cacheKey: String): ScheduleFetch<StopDetail>? {
        val row = dao.getDepartures(cacheKey) ?: return null
        val payload = json.decodeFromString(StopDetail.serializer(), row.payloadJson)
        return ScheduleFetch(payload, ScheduleDataSource.CACHE, row.fetchedAtEpochMs)
    }

    override suspend fun putStopDetail(
        cacheKey: String,
        response: StopDetail,
        fetchedAtEpochMs: Long,
    ) {
        dao.putDepartures(
            CachedDeparturesEntity(
                queryKey = cacheKey,
                payloadJson = json.encodeToString(StopDetail.serializer(), response),
                fetchedAtEpochMs = fetchedAtEpochMs,
            ),
        )
    }

    override suspend fun getRouteDetail(cacheKey: String): ScheduleFetch<RouteDetail>? {
        val row = dao.getDepartures(cacheKey) ?: return null
        val payload = json.decodeFromString(RouteDetail.serializer(), row.payloadJson)
        return ScheduleFetch(payload, ScheduleDataSource.CACHE, row.fetchedAtEpochMs)
    }

    override suspend fun putRouteDetail(
        cacheKey: String,
        response: RouteDetail,
        fetchedAtEpochMs: Long,
    ) {
        dao.putDepartures(
            CachedDeparturesEntity(
                queryKey = cacheKey,
                payloadJson = json.encodeToString(RouteDetail.serializer(), response),
                fetchedAtEpochMs = fetchedAtEpochMs,
            ),
        )
    }

    override suspend fun getRouteDepartures(cacheKey: String): ScheduleFetch<RouteDeparturesResponse>? {
        val row = dao.getDepartures(cacheKey) ?: return null
        val payload = json.decodeFromString(RouteDeparturesResponse.serializer(), row.payloadJson)
        return ScheduleFetch(payload, ScheduleDataSource.CACHE, row.fetchedAtEpochMs)
    }

    override suspend fun putRouteDepartures(
        cacheKey: String,
        response: RouteDeparturesResponse,
        fetchedAtEpochMs: Long,
    ) {
        dao.putDepartures(
            CachedDeparturesEntity(
                queryKey = cacheKey,
                payloadJson = json.encodeToString(RouteDeparturesResponse.serializer(), response),
                fetchedAtEpochMs = fetchedAtEpochMs,
            ),
        )
    }

    override suspend fun clear() {
        dao.clearNearby()
        dao.clearDepartures()
    }

    private fun nearbyKey(query: NearbyQuery): String =
        listOf(query.lat, query.lon, query.radiusM, query.limit).joinToString("|")
}
