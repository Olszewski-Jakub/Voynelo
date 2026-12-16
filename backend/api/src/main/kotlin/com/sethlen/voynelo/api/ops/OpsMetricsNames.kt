package com.sethlen.voynelo.api.ops // pragma: allowlist secret

/**
 * Micrometer metric names for Phase 6 ops/observability.
 * Import success/fail already exist under voynelo.feed.import.*; this object // pragma: allowlist secret
 * adds journey outcomes and RT freshness age without inventing a second namespace.
 */
object OpsMetricsNames {
    const val PREFIX: String = "voynelo" // pragma: allowlist secret

    const val FEED_IMPORT_SUCCESS: String = "voynelo.feed.import.success" // pragma: allowlist secret
    const val FEED_IMPORT_FAILURE: String = "voynelo.feed.import.failure" // pragma: allowlist secret

    const val JOURNEY_PLAN: String = "voynelo.journey.plan" // pragma: allowlist secret
    const val RT_FRESHNESS_AGE_SECONDS: String = "voynelo.realtime.freshness.age.seconds" // pragma: allowlist secret
    const val RT_FEEDS_LOADED: String = "voynelo.realtime.feeds.loaded" // pragma: allowlist secret
}
