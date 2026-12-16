package com.sethlen.voynelo.shared.data // pragma: allowlist secret

data class ApiConfig(
    val baseUrl: String,
) {
    init {
        require(baseUrl.isNotBlank()) { "API base URL must not be blank" }
    }

    companion object {
        val Default = ApiConfig(baseUrl = "http://10.0.2.2:8080") // pragma: allowlist secret
    }
}
