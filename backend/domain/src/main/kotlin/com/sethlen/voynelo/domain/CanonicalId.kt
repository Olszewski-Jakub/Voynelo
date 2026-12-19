package com.sethlen.voynelo.domain // pragma: allowlist secret

/**
 * Namespace-qualified external identity: `providerId/feedId/externalId`.
 * External IDs may themselves contain colons (common in GTFS stop_id values).
 */
data class CanonicalId(
    val providerId: ProviderId,
    val feedId: String,
    val externalId: String,
) {
    init {
        require(feedId.isNotBlank()) { "Feed id must not be blank" }
        require(externalId.isNotBlank()) { "External id must not be blank" }
        require('/' !in feedId) { "Feed id must not contain '/'" }
    }

    val value: String
        get() = "${providerId.value}/$feedId/$externalId"

    override fun toString(): String = value

    companion object {
        fun of(
            providerId: String,
            feedId: String,
            externalId: String,
        ): CanonicalId = CanonicalId(ProviderId(providerId), feedId, externalId)

        fun parse(raw: String): CanonicalId {
            require(raw.isNotBlank()) { "Canonical id must not be blank" }
            val first = raw.indexOf('/')
            val second = raw.indexOf('/', startIndex = first + 1)
            require(first > 0 && second > first + 1 && second < raw.lastIndex) {
                "Canonical id must be provider/feed/external, got '$raw'"
            }
            return CanonicalId(
                providerId = ProviderId(raw.substring(0, first)),
                feedId = raw.substring(first + 1, second),
                externalId = raw.substring(second + 1),
            )
        }
    }
}
