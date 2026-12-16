package com.sethlen.voynelo.data.schedule // pragma: allowlist secret

/** Canonical stop/route id: providerId/feedId/externalId */
data class CanonicalId(
    val providerId: String,
    val feedId: String,
    val externalId: String,
) {
    val path: String get() = "$providerId/$feedId/$externalId"

    companion object {
        fun parse(raw: String): CanonicalId? {
            val parts = raw.split('/', limit = 3)
            if (parts.size != 3) return null
            val (provider, feed, external) = parts
            if (provider.isBlank() || feed.isBlank() || external.isBlank()) return null
            return CanonicalId(provider, feed, external)
        }
    }
}
