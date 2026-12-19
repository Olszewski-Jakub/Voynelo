package com.sethlen.voynelo.shared.data // pragma: allowlist secret

import com.sethlen.voynelo.shared.domain.AppError // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.BboxVehiclePosition // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.BboxVehiclePositionsResponse // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.DisruptionsResponse // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ServiceAlertsResponse // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.VehiclePosition // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.VehiclePositionsResponse // pragma: allowlist secret
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.serialization.SerializationException

interface RealtimeRepository {
    suspend fun vehiclePositions(
        providerId: String,
        feedId: String,
    ): Result<VehiclePositionsResponse>

    /** Disruptions capability surface — OpenAPI path is /v1/alerts/{providerId}/{feedId}. */
    suspend fun serviceAlerts(
        providerId: String,
        feedId: String,
    ): Result<ServiceAlertsResponse>

    suspend fun vehiclePositionsInBbox(
        bbox: String,
        routeId: String? = null,
    ): Result<BboxVehiclePositionsResponse> =
        Result.failure(UnsupportedOperationException("bbox vehicles unused"))

    suspend fun disruptions(
        routeId: String? = null,
        stopId: String? = null,
    ): Result<DisruptionsResponse> =
        Result.failure(UnsupportedOperationException("disruptions unused"))
}

/**
 * Read-only GTFS-RT clients for vehicles and alerts.
 * Vehicles without GPS are never invented: the API omits them; we also drop any payload
 * entry that somehow lacks finite coordinates.
 */
class KtorRealtimeRepository(
    private val client: HttpClient,
) : RealtimeRepository {
    override suspend fun vehiclePositions(
        providerId: String,
        feedId: String,
    ): Result<VehiclePositionsResponse> =
        try {
            val response = client.get("v1/vehicles/$providerId/$feedId")
            if (!response.status.isSuccess()) {
                Result.failure(
                    RepositoryException(AppError.Http(response.status.value, response.bodyAsText())),
                )
            } else {
                val body = response.body<VehiclePositionsResponse>()
                Result.success(body.copy(vehicles = body.vehicles.filter(::hasGps)))
            }
        } catch (ex: SerializationException) {
            Result.failure(
                RepositoryException(AppError.Serialization(ex.message ?: "Bad vehicles payload"), ex),
            )
        } catch (ex: Throwable) {
            when (ex) {
                is RepositoryException -> Result.failure(ex)
                else ->
                    Result.failure(
                        RepositoryException(AppError.Network(ex.message ?: "Network failure"), ex),
                    )
            }
        }

    override suspend fun serviceAlerts(
        providerId: String,
        feedId: String,
    ): Result<ServiceAlertsResponse> =
        try {
            val response = client.get("v1/alerts/$providerId/$feedId")
            if (!response.status.isSuccess()) {
                Result.failure(
                    RepositoryException(AppError.Http(response.status.value, response.bodyAsText())),
                )
            } else {
                Result.success(response.body())
            }
        } catch (ex: SerializationException) {
            Result.failure(
                RepositoryException(AppError.Serialization(ex.message ?: "Bad alerts payload"), ex),
            )
        } catch (ex: Throwable) {
            when (ex) {
                is RepositoryException -> Result.failure(ex)
                else ->
                    Result.failure(
                        RepositoryException(AppError.Network(ex.message ?: "Network failure"), ex),
                    )
            }
        }

    override suspend fun vehiclePositionsInBbox(
        bbox: String,
        routeId: String?,
    ): Result<BboxVehiclePositionsResponse> =
        try {
            val response =
                client.get("v1/vehicles") {
                    parameter("bbox", bbox)
                    if (!routeId.isNullOrBlank()) parameter("routeId", routeId)
                }
            if (!response.status.isSuccess()) {
                Result.failure(
                    RepositoryException(AppError.Http(response.status.value, response.bodyAsText())),
                )
            } else {
                val body = response.body<BboxVehiclePositionsResponse>()
                Result.success(body.copy(vehicles = body.vehicles.filter(::hasBboxGps)))
            }
        } catch (ex: SerializationException) {
            Result.failure(
                RepositoryException(AppError.Serialization(ex.message ?: "Bad bbox vehicles payload"), ex),
            )
        } catch (ex: Throwable) {
            when (ex) {
                is RepositoryException -> Result.failure(ex)
                else ->
                    Result.failure(
                        RepositoryException(AppError.Network(ex.message ?: "Network failure"), ex),
                    )
            }
        }

    override suspend fun disruptions(
        routeId: String?,
        stopId: String?,
    ): Result<DisruptionsResponse> =
        try {
            val response =
                client.get("v1/disruptions") {
                    if (!routeId.isNullOrBlank()) parameter("routeId", routeId)
                    if (!stopId.isNullOrBlank()) parameter("stopId", stopId)
                }
            if (!response.status.isSuccess()) {
                Result.failure(
                    RepositoryException(AppError.Http(response.status.value, response.bodyAsText())),
                )
            } else {
                Result.success(response.body())
            }
        } catch (ex: SerializationException) {
            Result.failure(
                RepositoryException(AppError.Serialization(ex.message ?: "Bad disruptions payload"), ex),
            )
        } catch (ex: Throwable) {
            when (ex) {
                is RepositoryException -> Result.failure(ex)
                else ->
                    Result.failure(
                        RepositoryException(AppError.Network(ex.message ?: "Network failure"), ex),
                    )
            }
        }

    private fun hasGps(vehicle: VehiclePosition): Boolean = vehicle.lat.isFinite() && vehicle.lon.isFinite()

    private fun hasBboxGps(vehicle: BboxVehiclePosition): Boolean = vehicle.lat.isFinite() && vehicle.lon.isFinite()
}

