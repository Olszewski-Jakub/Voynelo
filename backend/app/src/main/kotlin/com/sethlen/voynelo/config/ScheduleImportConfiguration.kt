package com.sethlen.voynelo.config // pragma: allowlist secret

import com.sethlen.voynelo.domain.FeedType // pragma: allowlist secret
import com.sethlen.voynelo.domain.RegionId // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.PublishedScheduleScope // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.ScheduleImportRuntimeProperties // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.ScheduleImportSource // pragma: allowlist secret
import com.sethlen.voynelo.registry.ProviderRegistry // pragma: allowlist secret
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.core.annotation.Order
import org.springframework.jdbc.core.JdbcTemplate
import java.nio.file.Files
import java.nio.file.Path

@Configuration
class ScheduleImportConfiguration {
    @Bean
    fun publishedScheduleScope(
        jdbcTemplate: JdbcTemplate,
        properties: VoyneloProperties, // pragma: allowlist secret
        providerRegistry: ProviderRegistry,
    ): PublishedScheduleScope {
        val preferred =
            providerRegistry
                .findRegion(RegionId(properties.defaultRegion))
                ?.providers
                ?.map { it.id.value }
                .orEmpty()
        return PublishedScheduleScope(jdbcTemplate, preferred)
    }

    @Bean
    @Order(150)
    fun scheduleImportRuntimeProperties(
        properties: VoyneloProperties, // pragma: allowlist secret
        providerRegistry: ProviderRegistry,
    ): ScheduleImportRuntimeProperties {
        val fixtureMode = properties.dataMode.equals("fixture", ignoreCase = true) // pragma: allowlist secret
        val enabled = properties.scheduleImport.onStartup && fixtureMode // live polling no longer drops local fixture import // pragma: allowlist secret
        val repoRoot = resolveRepoRoot()

        val configured =
            properties.scheduleImport.sources.map { source ->
                ScheduleImportSource(
                    providerId = source.providerId,
                    feedId = source.feedId,
                    path = resolvePath(source.path, repoRoot).toAbsolutePath().normalize().toString(),
                    versionLabel = source.versionLabel,
                )
            }

        val discovered =
            if (configured.isNotEmpty()) {
                emptyList()
            } else {
                providerRegistry
                    .allRegions()
                    .flatMap { region -> region.providers }
                    .flatMap { provider ->
                        provider.feeds
                            .filter { it.type == FeedType.GTFS_SCHEDULE }
                            .mapNotNull { feed ->
                                val url = feed.url ?: return@mapNotNull null
                                if (!url.startsWith("file:", ignoreCase = true) &&
                                    Path.of(url).isAbsolute.not() &&
                                    !url.contains("/")
                                ) {
                                    return@mapNotNull null
                                }
                                // Local file:/path or relative path under repo — never http(s).
                                if (url.startsWith("http://", ignoreCase = true) ||
                                    url.startsWith("https://", ignoreCase = true)
                                ) {
                                    return@mapNotNull null
                                }
                                val pathPart =
                                    if (url.startsWith("file:", ignoreCase = true)) {
                                        url.removePrefix("file:").removePrefix("//")
                                    } else {
                                        url
                                    }
                                val resolved =
                                    resolvePath(pathPart, repoRoot).toAbsolutePath().normalize().toString()
                                ScheduleImportSource(
                                    providerId = provider.id.value,
                                    feedId = feed.id,
                                    path = resolved,
                                )
                            }
                    }
            }

        return ScheduleImportRuntimeProperties(
            enabled = enabled,
            sources = configured.ifEmpty { discovered },
        )
    }

    private fun resolvePath(
        configured: String,
        repoRoot: Path,
    ): Path {
        val direct = Path.of(configured)
        if (direct.isAbsolute && Files.exists(direct)) return direct
        val fromRoot = repoRoot.resolve(configured)
        if (Files.exists(fromRoot)) return fromRoot
        return direct
    }

    private fun resolveRepoRoot(): Path {
        var cursor = Path.of("").toAbsolutePath()
        repeat(8) {
            if (Files.isDirectory(cursor.resolve("config/regions")) &&
                Files.isDirectory(cursor.resolve("fixtures")) // pragma: allowlist secret
            ) {
                return cursor
            }
            cursor = cursor.parent ?: return@repeat
        }
        return Path.of("").toAbsolutePath()
    }
}
