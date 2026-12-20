package com.sethlen.voynelo.shared // pragma: allowlist secret

import com.sethlen.voynelo.shared.data.RepositoryException // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.AppError // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.DeparturesQuery // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetNearbyStopsUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetRouteDeparturesFetchUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetRouteDetailFetchUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetStopDetailFetchUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetTripDetailFetchUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetStopDeparturesUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.SearchScheduleFetchUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.NearbyQuery // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ScheduleFetchJson // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.userFacingHttpDetail // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.userFacingNetworkDetail // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.userFacingParseDetail // pragma: allowlist secret
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Callback facade for Swift nearby/departures screens.
 * Returns a JSON envelope with [ScheduleDataSource] provenance (NETWORK / CACHE / STALE).
 * Never invents stops, ETAs, or freshness — payloads come from SharedSdk schedule cache/API only.
 */
class ScheduleIosFacade {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun nearbyStops(
        useCase: GetNearbyStopsUseCase,
        lat: Double,
        lon: Double,
        radiusM: Int,
        limit: Int,
        callback: (String?, Exception?) -> Unit,
    ) {
        scope.launch {
            useCase(
                NearbyQuery(
                    lat = lat,
                    lon = lon,
                    radiusM = radiusM,
                    limit = limit,
                ),
            ).onSuccess { fetch ->
                callback(ScheduleFetchJson.encodeNearby(fetch), null)
            }.onFailure { throwable ->
                callback(null, Exception(throwable.toScheduleUserMessage()))
            }
        }
    }

    fun stopDepartures(
        useCase: GetStopDeparturesUseCase,
        providerId: String,
        feedId: String,
        externalId: String,
        serviceDate: String?,
        limit: Int,
        callback: (String?, Exception?) -> Unit,
    ) {
        scope.launch {
            useCase(
                DeparturesQuery(
                    providerId = providerId,
                    feedId = feedId,
                    externalId = externalId,
                    serviceDate = serviceDate,
                    limit = limit,
                ),
            ).onSuccess { fetch ->
                callback(ScheduleFetchJson.encodeDepartures(fetch), null)
            }.onFailure { throwable ->
                callback(null, Exception(throwable.toScheduleUserMessage()))
            }
        }
    }

    fun tripDetail(
        useCase: GetTripDetailFetchUseCase,
        providerId: String,
        feedId: String,
        externalId: String,
        serviceDate: String?,
        stopOffset: Int,
        shapeOffset: Int,
        callback: (String?, Exception?) -> Unit,
    ) {
        scope.launch {
            useCase(
                providerId = providerId,
                feedId = feedId,
                externalId = externalId,
                serviceDate = serviceDate,
                stopOffset = stopOffset,
                shapeOffset = shapeOffset,
            ).onSuccess { fetch ->
                callback(ScheduleFetchJson.encodeTripDetail(fetch), null)
            }.onFailure { throwable ->
                callback(null, Exception(throwable.toScheduleUserMessage()))
            }
        }
    }

    fun search(
        useCase: SearchScheduleFetchUseCase,
        q: String,
        limit: Int,
        stopOffset: Int,
        routeOffset: Int,
        callback: (String?, Exception?) -> Unit,
    ) {
        scope.launch {
            useCase(
                q = q,
                limit = limit,
                stopOffset = stopOffset,
                routeOffset = routeOffset,
            ).onSuccess { fetch ->
                callback(ScheduleFetchJson.encodeSearch(fetch), null)
            }.onFailure { throwable ->
                callback(null, Exception(throwable.toScheduleUserMessage()))
            }
        }
    }

    fun stopDetail(
        useCase: GetStopDetailFetchUseCase,
        providerId: String,
        feedId: String,
        externalId: String,
        routeOffset: Int,
        callback: (String?, Exception?) -> Unit,
    ) {
        scope.launch {
            useCase(
                providerId = providerId,
                feedId = feedId,
                externalId = externalId,
                routeOffset = routeOffset,
            ).onSuccess { fetch ->
                callback(ScheduleFetchJson.encodeStopDetail(fetch), null)
            }.onFailure { throwable ->
                callback(null, Exception(throwable.toScheduleUserMessage()))
            }
        }
    }

    fun routeDetail(
        useCase: GetRouteDetailFetchUseCase,
        providerId: String,
        feedId: String,
        externalId: String,
        serviceDate: String?,
        directionOffset: Int,
        shapeOffset: Int,
        stopOffset: Int,
        callback: (String?, Exception?) -> Unit,
    ) {
        scope.launch {
            useCase(
                providerId = providerId,
                feedId = feedId,
                externalId = externalId,
                serviceDate = serviceDate,
                directionOffset = directionOffset,
                shapeOffset = shapeOffset,
                stopOffset = stopOffset,
            ).onSuccess { fetch ->
                callback(ScheduleFetchJson.encodeRouteDetail(fetch), null)
            }.onFailure { throwable ->
                callback(null, Exception(throwable.toScheduleUserMessage()))
            }
        }
    }

    fun routeDepartures(
        useCase: GetRouteDeparturesFetchUseCase,
        providerId: String,
        feedId: String,
        externalId: String,
        serviceDate: String?,
        callback: (String?, Exception?) -> Unit,
    ) {
        scope.launch {
            useCase(
                providerId = providerId,
                feedId = feedId,
                externalId = externalId,
                serviceDate = serviceDate,
            ).onSuccess { fetch ->
                callback(ScheduleFetchJson.encodeRouteDepartures(fetch), null)
            }.onFailure { throwable ->
                callback(null, Exception(throwable.toScheduleUserMessage()))
            }
        }
    }
}

private fun Throwable.toScheduleUserMessage(): String =
    (this as? RepositoryException)?.error?.toScheduleUserMessage()
        ?: "Network failure"

private fun AppError.toScheduleUserMessage(): String =
    when (this) {
        is AppError.Network -> userFacingNetworkDetail(message)
        is AppError.Http -> "HTTP $status: ${userFacingHttpDetail(message)}"
        is AppError.Serialization -> userFacingParseDetail(message)
        is AppError.NotFound -> userFacingHttpDetail(message)
        is AppError.Offline -> userFacingNetworkDetail(message)
        is AppError.Unknown -> userFacingHttpDetail(message)
    }
