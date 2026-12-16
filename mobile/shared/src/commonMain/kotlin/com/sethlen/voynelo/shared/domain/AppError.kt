package com.sethlen.voynelo.shared.domain // pragma: allowlist secret

sealed class AppError {
    data class Network(val message: String) : AppError()

    data class Http(
        val status: Int,
        val message: String,
    ) : AppError()

    data class Serialization(val message: String) : AppError()

    data class Unknown(val message: String) : AppError()
}
