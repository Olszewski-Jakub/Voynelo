package com.sethlen.voynelo.shared.data // pragma: allowlist secret

import com.sethlen.voynelo.shared.domain.AppError // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.CapabilitiesSnapshot // pragma: allowlist secret
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess

interface CapabilitiesRepository {
    suspend fun fetchCapabilities(regionId: String): Result<CapabilitiesSnapshot>
}

class KtorCapabilitiesRepository(
    private val client: HttpClient,
) : CapabilitiesRepository {
    override suspend fun fetchCapabilities(regionId: String): Result<CapabilitiesSnapshot> =
        try {
            require(regionId.isNotBlank()) { "regionId must not be blank" }
            val response =
                client.get("v1/capabilities") {
                    parameter("region", regionId)
                }
            if (!response.status.isSuccess()) {
                Result.failure(
                    RepositoryException(
                        AppError.Http(response.status.value, response.bodyAsText()),
                    ),
                )
            } else {
                Result.success(response.body())
            }
        } catch (ex: Throwable) {
            Result.failure(RepositoryException(AppError.Network(ex.message ?: "Network failure"), ex))
        }
}
