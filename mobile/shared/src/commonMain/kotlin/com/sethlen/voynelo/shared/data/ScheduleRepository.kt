package com.sethlen.voynelo.shared.data // pragma: allowlist secret

import com.sethlen.voynelo.shared.data.local.ScheduleCache // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.local.ScheduleCachePolicy // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.AppError // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.DeparturesQuery // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.NearbyQuery // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.NearbyStopsResponse // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.RouteDetail // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.RouteDeparturesResponse // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ScheduleDataSource // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ScheduleFetch // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.SearchResponse // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.SearchScheduleUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.StopDeparturesResponse // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.StopDetail // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.TripDetail // pragma: allowlist secret
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.serialization.SerializationException

interface ScheduleRepository {
    suspend fun nearbyStops(query: NearbyQuery): Result<ScheduleFetch<NearbyStopsResponse>>

    suspend fun search(
        q: String,
        limit: Int = SearchScheduleUseCase.DEFAULT_LIMIT,
        stopOffset: Int = 0,
        routeOffset: Int = 0,
    ): Result<SearchResponse>

    suspend fun searchFetch(
        q: String,
        limit: Int = SearchScheduleUseCase.DEFAULT_LIMIT,
        stopOffset: Int = 0,
        routeOffset: Int = 0,
    ): Result<ScheduleFetch<SearchResponse>> =
        search(q, limit, stopOffset, routeOffset).map { response ->
            ScheduleFetch(response, ScheduleDataSource.NETWORK, 0L)
        }

    suspend fun routeDetail(
        providerId: String,
        feedId: String,
        externalId: String,
        serviceDate: String? = null,
        directionOffset: Int = 0,
        shapeOffset: Int = 0,
        stopOffset: Int = 0,
    ): Result<RouteDetail>

    suspend fun routeDetailFetch(
        providerId: String,
        feedId: String,
        externalId: String,
        serviceDate: String? = null,
        directionOffset: Int = 0,
        shapeOffset: Int = 0,
        stopOffset: Int = 0,
    ): Result<ScheduleFetch<RouteDetail>> =
        routeDetail(providerId, feedId, externalId, serviceDate, directionOffset, shapeOffset, stopOffset).map { route ->
            ScheduleFetch(route, ScheduleDataSource.NETWORK, 0L)
        }

    suspend fun routeDepartures(
        providerId: String,
        feedId: String,
        externalId: String,
        serviceDate: String? = null,
    ): Result<RouteDeparturesResponse>

    suspend fun routeDeparturesFetch(
        providerId: String,
        feedId: String,
        externalId: String,
        serviceDate: String? = null,
    ): Result<ScheduleFetch<RouteDeparturesResponse>> =
        routeDepartures(providerId, feedId, externalId, serviceDate).map { board ->
            ScheduleFetch(board, ScheduleDataSource.NETWORK, 0L)
        }

    suspend fun tripDetail(
        providerId: String,
        feedId: String,
        externalId: String,
        serviceDate: String? = null,
        stopOffset: Int = 0,
        shapeOffset: Int = 0,
    ): Result<TripDetail>

    suspend fun tripDetailFetch(
        providerId: String,
        feedId: String,
        externalId: String,
        serviceDate: String? = null,
        stopOffset: Int = 0,
        shapeOffset: Int = 0,
    ): Result<ScheduleFetch<TripDetail>> =
        tripDetail(providerId, feedId, externalId, serviceDate, stopOffset, shapeOffset).map { trip ->
            ScheduleFetch(trip, ScheduleDataSource.NETWORK, 0L)
        }

    suspend fun stopDetail(
        providerId: String,
        feedId: String,
        externalId: String,
        routeOffset: Int = 0,
    ): Result<StopDetail>

    suspend fun stopDetailFetch(
        providerId: String,
        feedId: String,
        externalId: String,
        routeOffset: Int = 0,
    ): Result<ScheduleFetch<StopDetail>> =
        stopDetail(providerId, feedId, externalId, routeOffset).map { stop ->
            ScheduleFetch(stop, ScheduleDataSource.NETWORK, 0L)
        }

    suspend fun stopDepartures(query: DeparturesQuery): Result<ScheduleFetch<StopDeparturesResponse>>
}

class KtorScheduleRepository(
    private val client: HttpClient,
    private val cache: ScheduleCache,
    private val clock: EpochClock = platformEpochClock(),
    private val cachePolicy: ScheduleCachePolicy = ScheduleCachePolicy(),
) : ScheduleRepository {
    override suspend fun nearbyStops(query: NearbyQuery): Result<ScheduleFetch<NearbyStopsResponse>> =
        try {
            val response =
                client.get("v1/stops/nearby") {
                    parameter("lat", query.lat)
                    parameter("lon", query.lon)
                    parameter("radiusM", query.radiusM)
                    parameter("limit", query.limit)
                }
            if (!response.status.isSuccess()) {
                return failureOrCacheNearby(query, httpError(response.status.value, response.bodyAsText()))
            }
            val body = response.body<NearbyStopsResponse>()
            val fetchedAt = clock.now()
            cache.putNearby(query, body, fetchedAt)
            Result.success(ScheduleFetch(body, ScheduleDataSource.NETWORK, fetchedAt))
        } catch (ex: SerializationException) {
            failureOrCacheNearby(
                query,
                RepositoryException(AppError.Serialization(ex.message ?: "Bad nearby payload"), ex),
            )
        } catch (ex: Throwable) {
            when (ex) {
                is RepositoryException -> failureOrCacheNearby(query, ex)
                else ->
                    failureOrCacheNearby(
                        query,
                        RepositoryException(AppError.Network(ex.message ?: "Network failure"), ex),
                    )
            }
        }

    override suspend fun search(
        q: String,
        limit: Int,
        stopOffset: Int,
        routeOffset: Int,
    ): Result<SearchResponse> =
        searchFetch(q, limit, stopOffset, routeOffset).map { it.data }

    override suspend fun searchFetch(
        q: String,
        limit: Int,
        stopOffset: Int,
        routeOffset: Int,
    ): Result<ScheduleFetch<SearchResponse>> {
        val cacheKey = searchCacheKey(q, limit, stopOffset, routeOffset)
        return try {
            val response =
                client.get("v1/search") {
                    parameter("q", q)
                    parameter("limit", limit)
                    parameter("stopOffset", stopOffset)
                    parameter("routeOffset", routeOffset)
                }
            if (!response.status.isSuccess()) {
                failureOrCacheSearch(cacheKey, httpError(response.status.value, response.bodyAsText()))
            } else {
                val body = response.body<SearchResponse>()
                val fetchedAt = clock.now()
                cache.putSearch(cacheKey, body, fetchedAt)
                Result.success(ScheduleFetch(body, ScheduleDataSource.NETWORK, fetchedAt))
            }
        } catch (ex: SerializationException) {
            failureOrCacheSearch(
                cacheKey,
                RepositoryException(AppError.Serialization(ex.message ?: "Bad search payload"), ex),
            )
        } catch (ex: Throwable) {
            when (ex) {
                is RepositoryException -> failureOrCacheSearch(cacheKey, ex)
                else ->
                    failureOrCacheSearch(
                        cacheKey,
                        RepositoryException(AppError.Network(ex.message ?: "Network failure"), ex),
                    )
            }
        }
    }

    override suspend fun routeDetail(
        providerId: String,
        feedId: String,
        externalId: String,
        serviceDate: String?,
        directionOffset: Int,
        shapeOffset: Int,
        stopOffset: Int,
    ): Result<RouteDetail> =
        routeDetailFetch(providerId, feedId, externalId, serviceDate, directionOffset, shapeOffset, stopOffset).map { it.data }

    override suspend fun routeDetailFetch(
        providerId: String,
        feedId: String,
        externalId: String,
        serviceDate: String?,
        directionOffset: Int,
        shapeOffset: Int,
        stopOffset: Int,
    ): Result<ScheduleFetch<RouteDetail>> {
        val cacheKey =
            routeDetailCacheKey(providerId, feedId, externalId, serviceDate, directionOffset, shapeOffset, stopOffset)
        return try {
            val response =
                client.get("v1/routes/$providerId/$feedId/$externalId") {
                    serviceDate?.takeIf { it.isNotBlank() }?.let { parameter("serviceDate", it) }
                    if (directionOffset > 0) parameter("directionOffset", directionOffset)
                    if (shapeOffset > 0) parameter("shapeOffset", shapeOffset)
                    if (stopOffset > 0) parameter("stopOffset", stopOffset)
                }
            when {
                response.status.value == 404 ->
                    failureOrCacheRouteDetail(
                        cacheKey,
                        RepositoryException(AppError.NotFound(response.bodyAsText().ifBlank { "Route not found" })),
                    )
                !response.status.isSuccess() ->
                    failureOrCacheRouteDetail(cacheKey, httpError(response.status.value, response.bodyAsText()))
                else -> {
                    val body = response.body<RouteDetail>()
                    val fetchedAt = clock.now()
                    cache.putRouteDetail(cacheKey, body, fetchedAt)
                    Result.success(ScheduleFetch(body, ScheduleDataSource.NETWORK, fetchedAt))
                }
            }
        } catch (ex: SerializationException) {
            failureOrCacheRouteDetail(
                cacheKey,
                RepositoryException(AppError.Serialization(ex.message ?: "Bad route payload"), ex),
            )
        } catch (ex: Throwable) {
            when (ex) {
                is RepositoryException -> failureOrCacheRouteDetail(cacheKey, ex)
                else ->
                    failureOrCacheRouteDetail(
                        cacheKey,
                        RepositoryException(AppError.Network(ex.message ?: "Network failure"), ex),
                    )
            }
        }
    }

    override suspend fun routeDepartures(
        providerId: String,
        feedId: String,
        externalId: String,
        serviceDate: String?,
    ): Result<RouteDeparturesResponse> =
        routeDeparturesFetch(providerId, feedId, externalId, serviceDate).map { it.data }

    override suspend fun routeDeparturesFetch(
        providerId: String,
        feedId: String,
        externalId: String,
        serviceDate: String?,
    ): Result<ScheduleFetch<RouteDeparturesResponse>> {
        val cacheKey = routeDeparturesCacheKey(providerId, feedId, externalId, serviceDate)
        return try {
            val path = "v1/routes/$providerId/$feedId/$externalId/departures"
            val pageSize = DeparturesQuery.DEFAULT_LIMIT
            val first = fetchRouteDeparturePage(path, serviceDate, pageSize, 0)
            val collected = first.departures.toMutableList()
            var offset = first.departures.size
            var lastSize = first.departures.size
            while (lastSize == pageSize && collected.size < DeparturesQuery.MAX_TIMETABLE_ROWS) {
                val page = fetchRouteDeparturePage(path, serviceDate, pageSize, offset)
                if (page.departures.isEmpty()) break
                collected += page.departures
                lastSize = page.departures.size
                offset += page.departures.size
            }
            val body = first.copy(departures = collected.take(DeparturesQuery.MAX_TIMETABLE_ROWS))
            val fetchedAt = clock.now()
            cache.putRouteDepartures(cacheKey, body, fetchedAt)
            Result.success(ScheduleFetch(body, ScheduleDataSource.NETWORK, fetchedAt))
        } catch (ex: SerializationException) {
            failureOrCacheRouteDepartures(
                cacheKey,
                RepositoryException(AppError.Serialization(ex.message ?: "Bad route timetable payload"), ex),
            )
        } catch (ex: Throwable) {
            when (ex) {
                is RepositoryException -> failureOrCacheRouteDepartures(cacheKey, ex)
                else ->
                    failureOrCacheRouteDepartures(
                        cacheKey,
                        RepositoryException(AppError.Network(ex.message ?: "Network failure"), ex),
                    )
            }
        }
    }

    override suspend fun tripDetail(
        providerId: String,
        feedId: String,
        externalId: String,
        serviceDate: String?,
        stopOffset: Int,
        shapeOffset: Int,
    ): Result<TripDetail> =
        tripDetailFetch(providerId, feedId, externalId, serviceDate, stopOffset, shapeOffset).map { it.data }

    override suspend fun tripDetailFetch(
        providerId: String,
        feedId: String,
        externalId: String,
        serviceDate: String?,
        stopOffset: Int,
        shapeOffset: Int,
    ): Result<ScheduleFetch<TripDetail>> {
        val cacheKey = tripDetailCacheKey(providerId, feedId, externalId, serviceDate, stopOffset, shapeOffset)
        return try {
            val response =
                client.get("v1/trips/$providerId/$feedId/$externalId") {
                    serviceDate?.let { parameter("serviceDate", it) }
                    if (stopOffset > 0) parameter("stopOffset", stopOffset)
                    if (shapeOffset > 0) parameter("shapeOffset", shapeOffset)
                }
            when {
                response.status.value == 404 ->
                    failureOrCacheTripDetail(
                        cacheKey,
                        RepositoryException(AppError.NotFound(response.bodyAsText().ifBlank { "Trip not found" })),
                    )
                !response.status.isSuccess() ->
                    failureOrCacheTripDetail(cacheKey, httpError(response.status.value, response.bodyAsText()))
                else -> {
                    val body = response.body<TripDetail>()
                    val fetchedAt = clock.now()
                    cache.putTripDetail(cacheKey, body, fetchedAt)
                    Result.success(ScheduleFetch(body, ScheduleDataSource.NETWORK, fetchedAt))
                }
            }
        } catch (ex: SerializationException) {
            failureOrCacheTripDetail(
                cacheKey,
                RepositoryException(AppError.Serialization(ex.message ?: "Bad trip payload"), ex),
            )
        } catch (ex: Throwable) {
            when (ex) {
                is RepositoryException -> failureOrCacheTripDetail(cacheKey, ex)
                else ->
                    failureOrCacheTripDetail(
                        cacheKey,
                        RepositoryException(AppError.Network(ex.message ?: "Network failure"), ex),
                    )
            }
        }
    }

    override suspend fun stopDetail(
        providerId: String,
        feedId: String,
        externalId: String,
        routeOffset: Int,
    ): Result<StopDetail> =
        stopDetailFetch(providerId, feedId, externalId, routeOffset).map { it.data }

    override suspend fun stopDetailFetch(
        providerId: String,
        feedId: String,
        externalId: String,
        routeOffset: Int,
    ): Result<ScheduleFetch<StopDetail>> {
        val cacheKey = stopDetailCacheKey(providerId, feedId, externalId, routeOffset)
        return try {
            val response =
                client.get("v1/stops/$providerId/$feedId/$externalId") {
                    parameter("routeOffset", routeOffset)
                }
            when {
                response.status.value == 404 ->
                    failureOrCacheStopDetail(
                        cacheKey,
                        RepositoryException(AppError.NotFound(response.bodyAsText().ifBlank { "Stop not found" })),
                    )
                !response.status.isSuccess() ->
                    failureOrCacheStopDetail(cacheKey, httpError(response.status.value, response.bodyAsText()))
                else -> {
                    val body = response.body<StopDetail>()
                    val fetchedAt = clock.now()
                    cache.putStopDetail(cacheKey, body, fetchedAt)
                    Result.success(ScheduleFetch(body, ScheduleDataSource.NETWORK, fetchedAt))
                }
            }
        } catch (ex: SerializationException) {
            failureOrCacheStopDetail(
                cacheKey,
                RepositoryException(AppError.Serialization(ex.message ?: "Bad stop payload"), ex),
            )
        } catch (ex: Throwable) {
            when (ex) {
                is RepositoryException -> failureOrCacheStopDetail(cacheKey, ex)
                else ->
                    failureOrCacheStopDetail(
                        cacheKey,
                        RepositoryException(AppError.Network(ex.message ?: "Network failure"), ex),
                    )
            }
        }
    }

    override suspend fun stopDepartures(query: DeparturesQuery): Result<ScheduleFetch<StopDeparturesResponse>> =
        try {
            val path =
                "v1/stops/${query.providerId}/${query.feedId}/${query.externalId}/departures"
            val body = fetchDeparturePages(path, query)
            val fetchedAt = clock.now()
            cache.putDepartures(query, body, fetchedAt)
            Result.success(ScheduleFetch(body, ScheduleDataSource.NETWORK, fetchedAt))
        } catch (ex: SerializationException) {
            failureOrCacheDepartures(
                query,
                RepositoryException(AppError.Serialization(ex.message ?: "Bad departures payload"), ex),
            )
        } catch (ex: Throwable) {
            when (ex) {
                is RepositoryException -> failureOrCacheDepartures(query, ex)
                else ->
                    failureOrCacheDepartures(
                        query,
                        RepositoryException(AppError.Network(ex.message ?: "Network failure"), ex),
                    )
            }
        }

    private suspend fun fetchDeparturePages(
        path: String,
        query: DeparturesQuery,
    ): StopDeparturesResponse {
        val pageSize = query.limit.coerceIn(1, DeparturesQuery.DEFAULT_LIMIT)
        val first = fetchDeparturePage(path, query, pageSize, query.offset)
        if (query.serviceDate.isNullOrBlank() || query.offset != 0) {
            return first
        }
        val collected = first.departures.toMutableList()
        var offset = query.offset + first.departures.size
        var lastSize = first.departures.size
        while (lastSize == pageSize && collected.size < DeparturesQuery.MAX_TIMETABLE_ROWS) {
            val page = fetchDeparturePage(path, query, pageSize, offset)
            if (page.departures.isEmpty()) break
            collected += page.departures
            lastSize = page.departures.size
            offset += page.departures.size
        }
        return first.copy(departures = collected.take(DeparturesQuery.MAX_TIMETABLE_ROWS))
    }

    private suspend fun fetchRouteDeparturePage(
        path: String,
        serviceDate: String?,
        limit: Int,
        offset: Int,
    ): RouteDeparturesResponse {
        val response =
            client.get(path) {
                serviceDate?.takeIf { it.isNotBlank() }?.let { parameter("serviceDate", it) }
                parameter("limit", limit)
                if (offset > 0) parameter("offset", offset)
            }
        when {
            response.status.value == 404 ->
                throw RepositoryException(AppError.NotFound(response.bodyAsText().ifBlank { "Route not found" }))
            !response.status.isSuccess() ->
                throw httpError(response.status.value, response.bodyAsText())
        }
        return response.body()
    }

    private suspend fun fetchDeparturePage(
        path: String,
        query: DeparturesQuery,
        limit: Int,
        offset: Int,
    ): StopDeparturesResponse {
        val response =
            client.get(path) {
                query.serviceDate?.let { parameter("serviceDate", it) }
                query.afterSeconds?.let { parameter("afterSeconds", it) }
                parameter("limit", limit)
                if (offset > 0) parameter("offset", offset)
            }
        when {
            response.status.value == 404 ->
                throw RepositoryException(AppError.NotFound(response.bodyAsText().ifBlank { "Stop not found" }))
            !response.status.isSuccess() ->
                throw httpError(response.status.value, response.bodyAsText())
        }
        return response.body()
    }

    private suspend fun failureOrCacheSearch(
        cacheKey: String,
        error: RepositoryException,
    ): Result<ScheduleFetch<SearchResponse>> {
        val cached = cache.getSearch(cacheKey) ?: return Result.failure(error)
        val source = cachePolicy.classifyNearby(cached.fetchedAtEpochMs, clock.now())
            ?: return Result.failure(error)
        return Result.success(cached.copy(source = source))
    }

    private fun searchCacheKey(
        q: String,
        limit: Int,
        stopOffset: Int,
        routeOffset: Int,
    ): String = listOf("search", q, limit, stopOffset, routeOffset).joinToString("|")

    private suspend fun failureOrCacheNearby(
        query: NearbyQuery,
        error: RepositoryException,
    ): Result<ScheduleFetch<NearbyStopsResponse>> {
        val cached = cache.getNearby(query) ?: return Result.failure(error)
        val source = cachePolicy.classifyNearby(cached.fetchedAtEpochMs, clock.now())
            ?: return Result.failure(error)
        return Result.success(cached.copy(source = source))
    }

    private suspend fun failureOrCacheTripDetail(
        cacheKey: String,
        error: RepositoryException,
    ): Result<ScheduleFetch<TripDetail>> {
        val cached = cache.getTripDetail(cacheKey) ?: return Result.failure(error)
        val source = cachePolicy.classifyDepartures(cached.fetchedAtEpochMs, clock.now())
            ?: return Result.failure(error)
        return Result.success(cached.copy(source = source))
    }

    private fun tripDetailCacheKey(
        providerId: String,
        feedId: String,
        externalId: String,
        serviceDate: String?,
        stopOffset: Int,
        shapeOffset: Int,
    ): String =
        listOf("trip-detail", providerId, feedId, externalId, serviceDate.orEmpty(), stopOffset, shapeOffset)
            .joinToString("|")

    private suspend fun failureOrCacheStopDetail(
        cacheKey: String,
        error: RepositoryException,
    ): Result<ScheduleFetch<StopDetail>> {
        val cached = cache.getStopDetail(cacheKey) ?: return Result.failure(error)
        val source = cachePolicy.classifyDepartures(cached.fetchedAtEpochMs, clock.now())
            ?: return Result.failure(error)
        return Result.success(cached.copy(source = source))
    }

    private fun stopDetailCacheKey(
        providerId: String,
        feedId: String,
        externalId: String,
        routeOffset: Int,
    ): String = listOf("stop-detail", providerId, feedId, externalId, routeOffset).joinToString("|")

    private suspend fun failureOrCacheRouteDetail(
        cacheKey: String,
        error: RepositoryException,
    ): Result<ScheduleFetch<RouteDetail>> {
        val cached = cache.getRouteDetail(cacheKey) ?: return Result.failure(error)
        val source = cachePolicy.classifyDepartures(cached.fetchedAtEpochMs, clock.now())
            ?: return Result.failure(error)
        return Result.success(cached.copy(source = source))
    }

    private fun routeDetailCacheKey(
        providerId: String,
        feedId: String,
        externalId: String,
        serviceDate: String?,
        directionOffset: Int,
        shapeOffset: Int,
        stopOffset: Int,
    ): String =
        listOf(
            "route-detail",
            providerId,
            feedId,
            externalId,
            serviceDate.orEmpty(),
            directionOffset,
            shapeOffset,
            stopOffset,
        ).joinToString("|")

    private suspend fun failureOrCacheRouteDepartures(
        cacheKey: String,
        error: RepositoryException,
    ): Result<ScheduleFetch<RouteDeparturesResponse>> {
        val cached = cache.getRouteDepartures(cacheKey) ?: return Result.failure(error)
        val source = cachePolicy.classifyDepartures(cached.fetchedAtEpochMs, clock.now())
            ?: return Result.failure(error)
        return Result.success(cached.copy(source = source))
    }

    private fun routeDeparturesCacheKey(
        providerId: String,
        feedId: String,
        externalId: String,
        serviceDate: String?,
    ): String = listOf("route", providerId, feedId, externalId, serviceDate.orEmpty()).joinToString("|")

    private suspend fun failureOrCacheDepartures(
        query: DeparturesQuery,
        error: RepositoryException,
    ): Result<ScheduleFetch<StopDeparturesResponse>> {
        val cached = cache.getDepartures(query) ?: return Result.failure(error)
        val source = cachePolicy.classifyDepartures(cached.fetchedAtEpochMs, clock.now())
            ?: return Result.failure(error)
        return Result.success(cached.copy(source = source))
    }

    private fun httpError(
        status: Int,
        body: String,
    ): RepositoryException =
        RepositoryException(
            when (status) {
                404 -> AppError.NotFound(body.ifBlank { "Not found" })
                else -> AppError.Http(status, body)
            },
        )
}
