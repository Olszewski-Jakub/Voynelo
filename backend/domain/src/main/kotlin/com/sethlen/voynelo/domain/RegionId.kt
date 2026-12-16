package com.sethlen.voynelo.domain // pragma: allowlist secret

@JvmInline
value class RegionId(val value: String) {
    init {
        require(value.isNotBlank()) { "Region id must not be blank" }
        require(REGION_ID_PATTERN.matches(value)) {
            "Region id must be lowercase alphanumeric with optional hyphens (got '$value')"
        }
    }

    override fun toString(): String = value

    companion object {
        private val REGION_ID_PATTERN = Regex("^[a-z][a-z0-9-]{0,31}$")
    }
}
