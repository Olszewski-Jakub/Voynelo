package com.sethlen.voynelo.persistence // pragma: allowlist secret

import com.sethlen.voynelo.registry.ProviderRegistry // pragma: allowlist secret
import com.sethlen.voynelo.registry.RegisteredRegion // pragma: allowlist secret
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class RegistryPersistenceService(
    private val jdbcTemplate: JdbcTemplate,
) {
    @Transactional
    fun syncFromRegistry(registry: ProviderRegistry) {
        registry.allRegions().forEach { region -> upsertRegion(region) }
    }

    private fun upsertRegion(region: RegisteredRegion) {
        jdbcTemplate.update(
            """
            INSERT INTO regions (id, country_code, name, time_zone, locales, currency, coverage_policy, updated_at)
            VALUES (?, ?, ?, ?, ?, ?, ?, now())
            ON CONFLICT (id) DO UPDATE SET
                country_code = EXCLUDED.country_code,
                name = EXCLUDED.name,
                time_zone = EXCLUDED.time_zone,
                locales = EXCLUDED.locales,
                currency = EXCLUDED.currency,
                coverage_policy = EXCLUDED.coverage_policy,
                updated_at = now()
            """.trimIndent(),
            region.id.value,
            region.countryCode,
            region.name,
            region.timeZone,
            region.locales.toTypedArray(),
            region.currency,
            region.coveragePolicy,
        )

        region.providers.forEach { provider ->
            jdbcTemplate.update(
                """
                INSERT INTO transport_providers (
                    id, region_id, name, enabled, documentation_url, attribution, license_status, updated_at
                ) VALUES (?, ?, ?, ?, ?, ?, ?, now())
                ON CONFLICT (id) DO UPDATE SET
                    region_id = EXCLUDED.region_id,
                    name = EXCLUDED.name,
                    enabled = EXCLUDED.enabled,
                    documentation_url = EXCLUDED.documentation_url,
                    attribution = EXCLUDED.attribution,
                    license_status = EXCLUDED.license_status,
                    updated_at = now()
                """.trimIndent(),
                provider.id.value,
                region.id.value,
                provider.name,
                provider.enabled,
                provider.documentation,
                provider.attribution,
                provider.licenseStatus,
            )

            provider.feeds.forEach { feed ->
                jdbcTemplate.update(
                    """
                    INSERT INTO feed_definitions (
                        id, provider_id, feed_type, entity_type, url, static_feed_ref,
                        enabled_in_live_mode, refresh_seconds, max_age_seconds, secret_env, capabilities, updated_at
                    ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, now())
                    ON CONFLICT (provider_id, id) DO UPDATE SET
                        feed_type = EXCLUDED.feed_type,
                        entity_type = EXCLUDED.entity_type,
                        url = EXCLUDED.url,
                        static_feed_ref = EXCLUDED.static_feed_ref,
                        enabled_in_live_mode = EXCLUDED.enabled_in_live_mode,
                        refresh_seconds = EXCLUDED.refresh_seconds,
                        max_age_seconds = EXCLUDED.max_age_seconds,
                        secret_env = EXCLUDED.secret_env,
                        capabilities = EXCLUDED.capabilities,
                        updated_at = now()
                    """.trimIndent(),
                    feed.id,
                    provider.id.value,
                    feed.type.name,
                    feed.entityType,
                    feed.url,
                    feed.staticFeedRef,
                    feed.enabledInLiveMode, // pragma: allowlist secret
                    feed.refreshSeconds,
                    feed.maxAgeSeconds,
                    feed.secretEnv,
                    feed.capabilities.toTypedArray(),
                )

                jdbcTemplate.update(
                    """
                    INSERT INTO feed_health (provider_id, feed_id, status, updated_at)
                    VALUES (?, ?, 'UNKNOWN', now())
                    ON CONFLICT (provider_id, feed_id) DO NOTHING
                    """.trimIndent(),
                    provider.id.value,
                    feed.id,
                )
            }
        }
    }
}
