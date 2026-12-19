package com.sethlen.voynelo.shared.data // pragma: allowlist secret

import com.sethlen.voynelo.shared.data.local.ScheduleCache // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.local.ScheduleCachePolicy // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.AppError // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.DeparturesQuery // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.NearbyQuery // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.NearbyStopsResponse // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.RouteDetail // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ScheduleDataSource // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ScheduleFetch // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.SearchResponse // pragma: allowlist secret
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
        limit: Int = 25,
    ): Result<SearchResponse>

    suspend fun routeDetail(
        providerId: String,
        feedId: String,
        externalId: String,
        serviceDate: String? = null,
    ): Result<RouteDetail>

    suspend fun tripDetail(
        providerId: String,
        feedId: String,
        externalId: String,
        serviceDate: String? = null,
    ): Result<TripDetail>

    suspend fun stopDetail(
        providerId: String,
        feedId: String,
        externalId: String,
    ): Result<StopDetail>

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
            Result.failure(RepositoryException(AppError.Serialization(ex.message ?: "Bad nearby payload"), ex))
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
    ): Result<SearchResponse> =
        try {
            val response =
                client.get("v1/search") {
                    parameter("q", q)
                    parameter("limit", limit)
                }
            if (!response.status.isSuccess()) {
                Result.failure(httpError(response.status.value, response.bodyAsText()))
            } else {
                Result.success(response.body())
            }
        } catch (ex: SerializationException) {
            Result.failure(RepositoryException(AppError.Serialization(ex.message ?: "Bad search payload"), ex))
        } catch (ex: Throwable) {
            when (ex) {
                is RepositoryException -> Result.failure(ex)
                else -> Result.failure(RepositoryException(AppError.Network(ex.message ?: "Network failure"), ex))
            }
        }

    override suspend fun routeDetail(
        providerId: String,
        feedId: String,
        externalId: String,
        serviceDate: String?,
    ): Result<RouteDetail> =
        try {
            val response =
                client.get("v1/routes/$providerId/$feedId/$externalId") {
                    serviceDate?.takeIf { it.isNotBlank() }?.let { parameter("serviceDate", it) }
                }
            when {
                response.status.value == 404 ->
                    Result.failure(
                        RepositoryException(AppError.NotFound(response.bodyAsText().ifBlank { "Route not found" })),
                    )
                !response.status.isSuccess() ->
                    Result.failure(httpError(response.status.value, response.bodyAsText()))
                else -> Result.success(response.body())
            }
        } catch (ex: SerializationException) {
            Result.failure(RepositoryException(AppError.Serialization(ex.message ?: "Bad route payload"), ex))
        } catch (ex: Throwable) {
            when (ex) {
                is RepositoryException -> Result.failure(ex)
                else -> Result.failure(RepositoryException(AppError.Network(ex.message ?: "Network failure"), ex))
            }
        }

    override suspend fun tripDetail(
        providerId: String,
        feedId: String,
        externalId: String,
        serviceDate: String?,
    ): Result<TripDetail> =
        try {
            val response =
                client.get("v1/trips/$providerId/$feedId/$externalId") {
                    serviceDate?.let { parameter("serviceDate", it) }
                }
            when {
                response.status.value == 404 ->
                    Result.failure(
                        RepositoryException(AppError.NotFound(response.bodyAsText().ifBlank { "Trip not found" })),
                    )
                !response.status.isSuccess() ->
                    Result.failure(httpError(response.status.value, response.bodyAsText()))
                else -> Result.success(response.body())
            }
        } catch (ex: SerializationException) {
            Result.failure(RepositoryException(AppError.Serialization(ex.message ?: "Bad trip payload"), ex))
        } catch (ex: Throwable) {
            when (ex) {
                is RepositoryException -> Result.failure(ex)
                else -> Result.failure(RepositoryException(AppError.Network(ex.message ?: "Network failure"), ex))
            }
        }

    override suspend fun stopDetail(
        providerId: String,
        feedId: String,
        externalId: String,
    ): Result<StopDetail> =
        try {
            val response = client.get("v1/stops/$providerId/$feedId/$externalId")
            when {
                response.status.value == 404 ->
                    Result.failure(
                        RepositoryException(AppError.NotFound(response.bodyAsText().ifBlank { "Stop not found" })),
                    )
                !response.status.isSuccess() ->
                    Result.failure(httpError(response.status.value, response.bodyAsText()))
                else -> Result.success(response.body())
            }
        } catch (ex: SerializationException) {
            Result.failure(RepositoryException(AppError.Serialization(ex.message ?: "Bad stop payload"), ex))
        } catch (ex: Throwable) {
            when (ex) {
                is RepositoryException -> Result.failure(ex)
                else -> Result.failure(RepositoryException(AppError.Network(ex.message ?: "Network failure"), ex))
            }
        }

    override suspend fun stopDepartures(query: DeparturesQuery): Result<ScheduleFetch<StopDeparturesResponse>> =
        try {
            val path =
                "v1/stops/${query.providerId}/${query.feedId}/${query.externalId}/departures"
            val response =
                client.get(path) {
                    query.serviceDate?.let { parameter("serviceDate", it) }
                    query.afterSeconds?.let { parameter("afterSeconds", it) }
                    parameter("limit", query.limit)
                }
            when {
                response.status.value == 404 ->
                    return failureOrCacheDepartures(
                        query,
                        RepositoryException(AppError.NotFound(response.bodyAsText().ifBlank { "Stop not found" })),
                    )
                !response.status.isSuccess() ->
                    return failureOrCacheDepartures(query, httpError(response.status.value, response.bodyAsText()))
            }
            val body = response.body<StopDeparturesResponse>()
            val fetchedAt = clock.now()
            cache.putDepartures(query, body, fetchedAt)
            Result.success(ScheduleFetch(body, ScheduleDataSource.NETWORK, fetchedAt))
        } catch (ex: SerializationException) {
            Result.failure(RepositoryException(AppError.Serialization(ex.message ?: "Bad departures payload"), ex))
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

    private suspend fun failureOrCacheNearby(
        query: NearbyQuery,
        error: RepositoryException,
    ): Result<ScheduleFetch<NearbyStopsResponse>> {
        val cached = cache.getNearby(query) ?: return Result.failure(error)
        val source = cachePolicy.classifyNearby(cached.fetchedAtEpochMs, clock.now())
            ?: return Result.failure(error)
        return Result.success(cached.copy(source = source))
    }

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
