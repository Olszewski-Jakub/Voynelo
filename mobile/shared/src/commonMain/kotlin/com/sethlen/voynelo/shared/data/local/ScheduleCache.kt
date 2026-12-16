package com.sethlen.voynelo.shared.data.local // pragma: allowlist secret

import com.sethlen.voynelo.shared.domain.DeparturesQuery // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.NearbyQuery // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.NearbyStopsResponse // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ScheduleDataSource // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ScheduleFetch // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.StopDeparturesResponse // pragma: allowlist secret

/**
 * Last-fetched offline cache for nearby stops and stop departures.
 *
 * Phase 4 ships an in-memory implementation. Room Multiplatform persistence is
 * reserved in [ScheduleCacheEntities] once KSP DAO codegen is verified on all
 * targets — see docs/PROGRESS.md T4-KMP follow-up.
 */
interface ScheduleCache {
    suspend fun getNearby(query: NearbyQuery): ScheduleFetch<NearbyStopsResponse>?

    suspend fun putNearby(query: NearbyQuery, response: NearbyStopsResponse, fetchedAtEpochMs: Long)

    suspend fun getDepartures(query: DeparturesQuery): ScheduleFetch<StopDeparturesResponse>?

    suspend fun putDepartures(
        query: DeparturesQuery,
        response: StopDeparturesResponse,
        fetchedAtEpochMs: Long,
    )

    suspend fun clear()
}

class InMemoryScheduleCache : ScheduleCache {
    private data class Entry<T>(
        val value: T,
        val fetchedAtEpochMs: Long,
    )

    private val nearby = linkedMapOf<String, Entry<NearbyStopsResponse>>()
    private val departures = linkedMapOf<String, Entry<StopDeparturesResponse>>()

    override suspend fun getNearby(query: NearbyQuery): ScheduleFetch<NearbyStopsResponse>? {
        val entry = nearby[nearbyKey(query)] ?: return null
        return ScheduleFetch(entry.value, ScheduleDataSource.CACHE, entry.fetchedAtEpochMs)
    }

    override suspend fun putNearby(
        query: NearbyQuery,
        response: NearbyStopsResponse,
        fetchedAtEpochMs: Long,
    ) {
        nearby[nearbyKey(query)] = Entry(response, fetchedAtEpochMs)
    }

    override suspend fun getDepartures(query: DeparturesQuery): ScheduleFetch<StopDeparturesResponse>? {
        val entry = departures[query.cacheKey] ?: return null
        return ScheduleFetch(entry.value, ScheduleDataSource.CACHE, entry.fetchedAtEpochMs)
    }

    override suspend fun putDepartures(
        query: DeparturesQuery,
        response: StopDeparturesResponse,
        fetchedAtEpochMs: Long,
    ) {
        departures[query.cacheKey] = Entry(response, fetchedAtEpochMs)
    }

    override suspend fun clear() {
        nearby.clear()
        departures.clear()
    }

    private fun nearbyKey(query: NearbyQuery): String =
        listOf(query.lat, query.lon, query.radiusM, query.limit).joinToString("|")
}
