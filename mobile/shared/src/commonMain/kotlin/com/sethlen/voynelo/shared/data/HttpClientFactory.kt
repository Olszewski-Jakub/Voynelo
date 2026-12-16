package com.sethlen.voynelo.shared.data // pragma: allowlist secret

import io.ktor.client.HttpClient
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logger
import io.ktor.client.plugins.logging.Logging
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

expect fun createPlatformHttpClient(): HttpClient

object HttpClientFactory {
    fun create(apiConfig: ApiConfig): HttpClient =
        createPlatformHttpClient().config {
            expectSuccess = false // pragma: allowlist secret
            install(ContentNegotiation) {
                json(
                    Json {
                        ignoreUnknownKeys = true
                        isLenient = true
                        explicitNulls = false // pragma: allowlist secret
                    },
                )
            }
            install(Logging) {
                logger =
                    object : Logger {
                        override fun log(message: String) {
                            // Avoid logging secrets; Phase 0 has none on the wire.
                            println(message)
                        }
                    }
                level = LogLevel.INFO
            }
            defaultRequest {
                url(apiConfig.baseUrl.trimEnd('/') + "/")
                contentType(ContentType.Application.Json)
            }
        }
}
