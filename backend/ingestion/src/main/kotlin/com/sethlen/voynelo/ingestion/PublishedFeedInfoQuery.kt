package com.sethlen.voynelo.ingestion // pragma: allowlist secret

import com.sethlen.voynelo.registry.PublishedScheduleFeed // pragma: allowlist secret
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Service
import java.time.LocalDate

/**
 * Reads published GTFS feed_info from imported schedule snapshots.
 * Missing rows stay absent. Contact email is stored nowhere and is not published.
 */
@Service
class PublishedFeedInfoQuery(
    private val jdbcTemplate: JdbcTemplate,
) {
    fun publishedSchedules(): List<PublishedScheduleFeed> =
        jdbcTemplate.query(
            """
            SELECT snap.provider_id, snap.feed_id, info.publisher_name, info.publisher_url,
                   info.feed_version, info.feed_lang, info.feed_start_date, info.feed_end_date
            FROM gtfs_feed_info info
            JOIN gtfs_snapshots snap ON snap.id = info.snapshot_id
            WHERE snap.status = 'PUBLISHED'
            ORDER BY snap.provider_id, snap.feed_id
            """.trimIndent(),
        ) { rs, _ ->
            PublishedScheduleFeed(
                providerId = rs.getString("provider_id"),
                feedId = rs.getString("feed_id"),
                publisherName = rs.getString("publisher_name"),
                publisherUrl = publishedHttpUrl(rs.getString("publisher_url")),
                feedVersion = rs.getString("feed_version")?.trim()?.takeIf { it.isNotEmpty() },
                feedLang = rs.getString("feed_lang")?.trim()?.takeIf { it.isNotEmpty() },
                feedStartDate = rs.getObject("feed_start_date", LocalDate::class.java)?.toString(),
                feedEndDate = rs.getObject("feed_end_date", LocalDate::class.java)?.toString(),
            )
        }

    private fun publishedHttpUrl(raw: String?): String? {
        val value = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        if (value.any { it.isWhitespace() }) return null
        val scheme = value.substringBefore("://", missingDelimiterValue = "").lowercase()
        if (scheme != "http" && scheme != "https") return null
        return value
    }
}
