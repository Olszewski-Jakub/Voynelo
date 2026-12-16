package com.sethlen.voynelo.shared.data // pragma: allowlist secret

import com.sethlen.voynelo.shared.domain.AppError // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.CoverageSnapshot // pragma: allowlist secret
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess

interface CoverageRepository {
    suspend fun fetchCoverage(): Result<CoverageSnapshot>
}

class KtorCoverageRepository(
    private val client: HttpClient,
) : CoverageRepository {
    override suspend fun fetchCoverage(): Result<CoverageSnapshot> =
        try {
            val response = client.get("v1/coverage")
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

class RepositoryException(
    val error: AppError,
    cause: Throwable? = null,
) : Exception(error.toString(), cause)
