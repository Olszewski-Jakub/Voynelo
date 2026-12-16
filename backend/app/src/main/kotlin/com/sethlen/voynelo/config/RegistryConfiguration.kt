package com.sethlen.voynelo.config // pragma: allowlist secret

import com.sethlen.voynelo.persistence.FeedHealthService // pragma: allowlist secret
import com.sethlen.voynelo.persistence.RegistryPersistenceService // pragma: allowlist secret
import com.sethlen.voynelo.registry.ProviderRegistry // pragma: allowlist secret
import org.slf4j.LoggerFactory
import org.springframework.boot.ApplicationRunner
import org.springframework.context.annotation.Bean
import org.springframework.core.annotation.Order
import org.springframework.context.annotation.Configuration
import org.springframework.core.io.ResourceLoader
import java.nio.file.Files
import java.nio.file.Path

@Configuration
class RegistryConfiguration {
    private val log = LoggerFactory.getLogger(javaClass)

    @Bean
    fun providerRegistry(
        properties: VoyneloProperties, // pragma: allowlist secret
        resourceLoader: ResourceLoader,
    ): ProviderRegistry {
        val directory = resolveConfigDir(properties.regionConfigDir, resourceLoader)
        log.info("Loading region manifests from {}", directory.toAbsolutePath())
        val registry = ProviderRegistry.loadFromDirectory(directory)
        log.info(
            "Loaded {} region(s); live polling enabled={}",
            registry.allRegions().size,
            properties.enableLivePolling, // pragma: allowlist secret
        )
        if (properties.enableLivePolling) { // pragma: allowlist secret
            log.warn("Live polling flag is true — Phase 0 still does not start external pollers")
        }
        return registry
    }

    @Bean
    @Order(100)
    fun registrySyncRunner(
        properties: VoyneloProperties, // pragma: allowlist secret
        providerRegistry: ProviderRegistry,
        registryPersistenceService: RegistryPersistenceService,
        feedHealthService: FeedHealthService,
    ): ApplicationRunner =
        ApplicationRunner {
            if (!properties.syncRegistryOnStartup) {
                log.info("Skipping registry persistence sync (voynelo.sync-registry-on-startup=false)") // pragma: allowlist secret
                return@ApplicationRunner
            }
            registryPersistenceService.syncFromRegistry(providerRegistry)
            var disabled = 0
            providerRegistry.allRegions().forEach { region ->
                region.providers.forEach { provider ->
                    provider.feeds.forEach { feed ->
                        val liveAllowed = properties.enableLivePolling && feed.enabledInLiveMode // pragma: allowlist secret
                        if (!liveAllowed) {
                            feedHealthService.markDisabled(provider.id.value, feed.id)
                            disabled += 1
                        }
                    }
                }
            }
            log.info(
                "Synced provider registry into PostgreSQL; marked {} feed(s) DISABLED while live polling is inactive",
                disabled,
            )
        }

    private fun resolveConfigDir(
        configured: String,
        resourceLoader: ResourceLoader,
    ): Path {
        val direct = Path.of(configured)
        if (Files.isDirectory(direct)) {
            return direct
        }
        // Walk up from CWD for monorepo launches (backend/ vs repo root).
        var cursor = Path.of("").toAbsolutePath()
        repeat(6) {
            val candidate = cursor.resolve(configured)
            if (Files.isDirectory(candidate)) {
                return candidate
            }
            cursor = cursor.parent ?: return@repeat
        }
        val resource = resourceLoader.getResource("classpath:regions/")
        if (resource.exists() && resource.isFile) {
            return Path.of(resource.uri)
        }
        if (resource.exists()) {
            // Exploded classpath directory
            runCatching { return Path.of(resource.uri) }
        }
        error(
            "Region config directory not found at '$configured'. " +
                "Run from the repository root or set voynelo.region-config-dir.", // pragma: allowlist secret
        )
    }
}
