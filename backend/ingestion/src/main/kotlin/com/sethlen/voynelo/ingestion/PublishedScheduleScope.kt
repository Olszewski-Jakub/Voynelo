package com.sethlen.voynelo.ingestion // pragma: allowlist secret

import org.springframework.jdbc.core.JdbcTemplate

/**
 * Chooses which published schedule providers nearby/search may return.
 *
 * When any [preferredProviderIds] snapshot is PUBLISHED, only those providers
 * are in scope. Otherwise every published snapshot is in scope so a synthetic
 * demo pack can still serve the default development path. // pragma: allowlist secret
 *
 * Canonical route/stop lookups stay unscoped because their ids already name
 * the provider.
 */
class PublishedScheduleScope(
    private val jdbcTemplate: JdbcTemplate,
    private val preferredProviderIds: List<String>,
) {
    fun activeProviderIds(): List<String>? {
        val preferred = preferredProviderIds.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (preferred.isEmpty()) {
            return null
        }
        val placeholders = preferred.joinToString(",") { "?" }
        val published =
            jdbcTemplate.queryForObject(
                """
                SELECT count(*) FROM gtfs_snapshots
                WHERE status = 'PUBLISHED'
                  AND provider_id IN ($placeholders)
                """.trimIndent(),
                Long::class.java,
                *preferred.toTypedArray(),
            ) ?: 0L
        return if (published > 0L) preferred else null
    }

    fun sqlAndArgs(alias: String = "snap"): Pair<String, List<String>> {
        val ids = activeProviderIds() ?: return "" to emptyList()
        val placeholders = ids.joinToString(",") { "?" }
        return " AND $alias.provider_id IN ($placeholders)" to ids
    }
}
