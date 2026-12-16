package com.sethlen.voynelo.registry // pragma: allowlist secret

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.nio.file.Path

class ProviderRegistryTest {
    private val repoRoot = Path.of("").toAbsolutePath().let { start ->
        generateSequence(start) { it.parent }.first { candidate ->
            candidate.resolve("config/regions").toFile().isDirectory
        }
    }

    @Test
    fun `registry loads multiple regions without ireland hardcoding`() {
        val registry = ProviderRegistry.loadFromDirectory(repoRoot.resolve("config/regions"))
        val ids = registry.allRegions().map { it.id.value }
        assertThat(ids).contains("ie", "xx-aurora")
        val coverage = registry.coverage()
        assertThat(coverage.regions).hasSizeGreaterThanOrEqualTo(2)
        assertThat(ImplementedCapabilities.phase1Schedule.map { it.name.lowercase() })
            .contains("coverage", "nearby_stops", "search", "departures")
            .doesNotContain("journey_planning")
    }
}
