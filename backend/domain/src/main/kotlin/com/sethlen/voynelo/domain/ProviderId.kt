package com.sethlen.voynelo.domain // pragma: allowlist secret

@JvmInline
value class ProviderId(val value: String) {
    init {
        require(value.isNotBlank()) { "Provider id must not be blank" }
        require(PROVIDER_ID_PATTERN.matches(value)) {
            "Provider id must be namespace-qualified (region.provider), got '$value'"
        }
    }

    override fun toString(): String = value

    companion object {
        private val PROVIDER_ID_PATTERN = Regex("^[a-z][a-z0-9-]*\\.[a-z][a-z0-9-]*$")
    }
}
