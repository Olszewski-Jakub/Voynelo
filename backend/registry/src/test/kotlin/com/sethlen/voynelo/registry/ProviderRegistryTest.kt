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
        assertThat(ImplementedCapabilities.phase2Realtime.map { it.name.lowercase() })
            .contains(
                "coverage",
                "nearby_stops",
                "search",
                "departures",
                "journey_planning",
                "live_vehicles",
                "disruptions",
            )
    }

    @Test
    fun `coverage surfaces attribution and honest live verification`() {
        val registry = ProviderRegistry.loadFromDirectory(repoRoot.resolve("config/regions"))
        val coverage = registry.coverage()
        val ireland = coverage.regions.single { it.id == "ie" }
        assertThat(ireland.attributions).isNotEmpty
        assertThat(ireland.providers).allMatch { it.attribution != null && it.licenseStatus != null }
        assertThat(ireland.providers).allMatch { !it.liveFeedsVerified }
        assertThat(ireland.providers.flatMap { it.feeds }).isNotEmpty
        assertThat(ireland.providers.flatMap { it.feeds })
            .allMatch { it.liveVerification == "live-disabled" || it.liveVerification == "unverified" }

        val aurora = coverage.regions.single { it.id == "xx-aurora" }
        assertThat(aurora.attributions.single()).contains("Synthetic")
        assertThat(coverage.notes).anyMatch { it.contains("unverified") }
    }

    @Test
    fun `capabilities include attribution metadata`() {
        val registry = ProviderRegistry.loadFromDirectory(repoRoot.resolve("config/regions"))
        val region = registry.allRegions().single { it.id.value == "ie" }
        val caps = ImplementedCapabilities.forRegion(region)
        assertThat(caps["attributions"] as List<*>).isNotEmpty
        assertThat(caps["licenseStatuses"] as List<*>).isNotEmpty
    }

    @Test
    fun `T6-COV demo region is synthetic and ireland live feeds default off`() {
        val registry = ProviderRegistry.loadFromDirectory(repoRoot.resolve("config/regions"))
        val coverage = registry.coverage()

        val ireland = coverage.regions.single { it.id == "ie" }
        assertThat(ireland.providers).isNotEmpty
        assertThat(ireland.providers).allMatch { !it.liveFeedsVerified }
        assertThat(ireland.providers.flatMap { it.feeds })
            .allMatch { !it.enabledInLiveMode } // pragma: allowlist secret
        assertThat(ireland.providers.flatMap { it.feeds })
            .allMatch { it.liveVerification == "live-disabled" }

        val nta = ireland.providers.single { it.id == "ie.nta" }
        assertThat(nta.enabled).isTrue()
        assertThat(nta.licenseStatus).isEqualTo("verify-before-publication")
        assertThat(nta.livePollingEnabledFeeds).isZero()

        val irishRail = ireland.providers.single { it.id == "ie.irishrail" }
        val luas = ireland.providers.single { it.id == "ie.luas" }
        assertThat(irishRail.enabled).isFalse() // pragma: allowlist secret
        assertThat(luas.enabled).isFalse() // pragma: allowlist secret
        assertThat(irishRail.feedCount).isZero()
        assertThat(luas.feedCount).isZero()

        val auroraRegion = registry.allRegions().single { it.id.value == "xx-aurora" }
        assertThat(auroraRegion.name).containsIgnoringCase("Synthetic")
        assertThat(auroraRegion.coveragePolicy).containsIgnoringCase("fixture") // pragma: allowlist secret
        val auroraProvider = auroraRegion.providers.single()
        assertThat(auroraProvider.licenseStatus).containsIgnoringCase("synthetic")
        assertThat(auroraProvider.attribution).containsIgnoringCase("Synthetic")
        assertThat(auroraProvider.feeds).allMatch { !it.enabledInLiveMode } // pragma: allowlist secret

        val auroraCoverage = coverage.regions.single { it.id == "xx-aurora" }
        assertThat(auroraCoverage.providers).allMatch { !it.liveFeedsVerified }
        assertThat(coverage.notes).anyMatch { it.contains("Synthetic", ignoreCase = true) }
    }
}
