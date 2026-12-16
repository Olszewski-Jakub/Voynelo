package com.sethlen.voynelo.regionconfig // pragma: allowlist secret

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import java.nio.file.Path

class RegionManifestLoaderTest {
    private val loader = RegionManifestLoader()
    private val repoRoot = Path.of("").toAbsolutePath().let { start ->
        generateSequence(start) { it.parent }.first { candidate ->
            candidate.resolve("config/regions/ie.yaml").toFile().exists()
        }
    }

    @Test
    fun `loads ireland manifest`() {
        val manifest = loader.loadFile(repoRoot.resolve("config/regions/ie.yaml"))
        assertThat(manifest.region.id).isEqualTo("ie")
        assertThat(manifest.providers).isNotEmpty
        assertThat(manifest.providers.first().feeds.any { it.enabledInLiveMode }).isFalse() // pragma: allowlist secret
    }

    @Test
    fun `loads synthetic aurora manifest`() {
        val manifest = loader.loadFile(repoRoot.resolve("config/regions/xx-aurora.yaml"))
        assertThat(manifest.region.id).isEqualTo("xx-aurora")
        assertThat(manifest.region.countryCode).isEqualTo("XX")
        assertThat(manifest.providers.single().id).isEqualTo("xx-aurora.transit")
    }

    @Test
    fun `rejects invalid currency and blank provider name`() {
        val yaml =
            """
            schemaVersion: 1
            region:
              id: zz
              countryCode: ZZ
              name: Broken
              timeZone: UTC
              locales: [en]
              currency: NOTREAL
              coveragePolicy: test
            providers:
              - id: zz.bad
                name: ""
                feeds: []
            """.trimIndent()
        assertThatThrownBy { loader.load(yaml.byteInputStream(), "broken.yaml") }
            .isInstanceOf(RegionManifestValidationException::class.java)
            .hasMessageContaining("currency")
    }

    @Test
    fun `rejects non-https feed urls`() {
        val yaml =
            """
            schemaVersion: 1
            region:
              id: zz
              countryCode: ZZ
              name: Broken
              timeZone: UTC
              locales: [en]
              currency: USD
              coveragePolicy: test
            providers:
              - id: zz.bad
                name: Bad
                feeds:
                  - id: schedules
                    type: gtfs-schedule
                    url: http://insecure.example/gtfs.zip
            """.trimIndent()
        assertThatThrownBy { loader.load(yaml.byteInputStream(), "insecure.yaml") }
            .isInstanceOf(RegionManifestValidationException::class.java)
            .hasMessageContaining("https")
    }
}
