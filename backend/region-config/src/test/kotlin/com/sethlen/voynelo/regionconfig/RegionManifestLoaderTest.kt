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
    fun `loads ireland manifest with live polling disabled`() {
        val manifest = loader.loadFile(repoRoot.resolve("config/regions/ie.yaml"))
        assertThat(manifest.region.id).isEqualTo("ie")
        assertThat(manifest.providers).isNotEmpty
        assertThat(manifest.providers.first().attribution).isNotBlank
        assertThat(manifest.providers.first().licenseStatus).isNotBlank
        assertThat(manifest.providers.first().feeds.any { it.enabledInLiveMode }).isFalse() // pragma: allowlist secret
    }

    @Test
    fun `loads synthetic aurora manifest for demo`() {
        val manifest = loader.loadFile(repoRoot.resolve("config/regions/xx-aurora.yaml"))
        assertThat(manifest.region.id).isEqualTo("xx-aurora")
        assertThat(manifest.region.countryCode).isEqualTo("XX")
        assertThat(manifest.providers.single().id).isEqualTo("xx-aurora.transit")
        assertThat(manifest.providers.single().enabled).isTrue()
        assertThat(manifest.providers.single().attribution).contains("Synthetic")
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
                attribution: "x"
                licenseStatus: "unverified"
                feeds: []
            """.trimIndent()
        assertThatThrownBy { loader.load(yaml.byteInputStream(), "broken.yaml") }
            .isInstanceOf(RegionManifestValidationException::class.java)
            .hasMessageContaining("currency")
    }

    @Test
    fun `rejects non-https feed urls`() {
        assertThatThrownBy { loader.load(baseManifest("""
                  - id: schedules
                    type: gtfs-schedule
                    url: http://insecure.example/gtfs.zip
                    proposedRefreshSeconds: 3600
                    capabilities: [schedules]
        """).byteInputStream(), "insecure.yaml") }
            .isInstanceOf(RegionManifestValidationException::class.java)
            .hasMessageContaining("https")
    }

    @Test
    fun `rejects absolute file urls`() {
        assertThatThrownBy { loader.load(baseManifest("""
                  - id: schedules
                    type: gtfs-schedule
                    url: file:///etc/passwd
                    proposedRefreshSeconds: 3600
                    capabilities: [schedules]
        """).byteInputStream(), "abs-file.yaml") }
            .isInstanceOf(RegionManifestValidationException::class.java)
            .hasMessageContaining("relative")
    }

    @Test
    fun `rejects file urls with parent traversal`() {
        assertThatThrownBy { loader.load(baseManifest("""
                  - id: schedules
                    type: gtfs-schedule
                    url: file:foo/../secret/gtfs.zip
                    proposedRefreshSeconds: 3600
                    capabilities: [schedules]
        """).byteInputStream(), "traversal.yaml") }
            .isInstanceOf(RegionManifestValidationException::class.java)
            .hasMessageContaining("relative")
    }

    @Test
    fun `rejects missing staticFeedRef on realtime feeds`() {
        assertThatThrownBy { loader.load(baseManifest("""
                  - id: trip-updates
                    type: gtfs-realtime
                    entityType: trip-update
                    url: https://example.invalid/TripUpdates
                    proposedRefreshSeconds: 30
                    proposedMaxAgeSeconds: 90
                    capabilities: [trip-updates]
        """).byteInputStream(), "no-static-ref.yaml") }
            .isInstanceOf(RegionManifestValidationException::class.java)
            .hasMessageContaining("staticFeedRef")
    }

    @Test
    fun `rejects staticFeedRef pointing at non-schedule feed`() {
        assertThatThrownBy { loader.load(baseManifest("""
                  - id: trip-updates
                    type: gtfs-realtime
                    entityType: trip-update
                    staticFeedRef: vehicles
                    url: https://example.invalid/TripUpdates
                    proposedRefreshSeconds: 30
                    proposedMaxAgeSeconds: 90
                    capabilities: [trip-updates]
                  - id: vehicles
                    type: gtfs-realtime
                    entityType: vehicle-position
                    staticFeedRef: trip-updates
                    url: https://example.invalid/Vehicles
                    proposedRefreshSeconds: 30
                    proposedMaxAgeSeconds: 90
                    capabilities: [vehicle-positions]
        """).byteInputStream(), "bad-static-ref.yaml") }
            .isInstanceOf(RegionManifestValidationException::class.java)
            .hasMessageContaining("schedule")
    }

    @Test
    fun `rejects api-key auth without valid secretEnv`() {
        assertThatThrownBy { loader.load(baseManifest("""
                  - id: schedules
                    type: gtfs-schedule
                    url: https://example.invalid/gtfs.zip
                    proposedRefreshSeconds: 3600
                    capabilities: [schedules]
                  - id: trip-updates
                    type: gtfs-realtime
                    entityType: trip-update
                    staticFeedRef: schedules
                    url: https://example.invalid/TripUpdates
                    proposedRefreshSeconds: 30
                    proposedMaxAgeSeconds: 90
                    authentication:
                      type: api-key
                      secretEnv: "not-valid"
                      header: X-Api-Key
                    capabilities: [trip-updates]
        """).byteInputStream(), "bad-secret.yaml") }
            .isInstanceOf(RegionManifestValidationException::class.java)
            .hasMessageContaining("secretEnv")
    }

    @Test
    fun `rejects refresh above realtime bound`() {
        assertThatThrownBy { loader.load(baseManifest("""
                  - id: schedules
                    type: gtfs-schedule
                    url: https://example.invalid/gtfs.zip
                    proposedRefreshSeconds: 3600
                    capabilities: [schedules]
                  - id: trip-updates
                    type: gtfs-realtime
                    entityType: trip-update
                    staticFeedRef: schedules
                    url: https://example.invalid/TripUpdates
                    proposedRefreshSeconds: 7200
                    proposedMaxAgeSeconds: 9000
                    capabilities: [trip-updates]
        """).byteInputStream(), "refresh-bound.yaml") }
            .isInstanceOf(RegionManifestValidationException::class.java)
            .hasMessageContaining("proposedRefreshSeconds")
    }

    @Test
    fun `rejects maxAge below refresh`() {
        assertThatThrownBy { loader.load(baseManifest("""
                  - id: schedules
                    type: gtfs-schedule
                    url: https://example.invalid/gtfs.zip
                    proposedRefreshSeconds: 3600
                    capabilities: [schedules]
                  - id: trip-updates
                    type: gtfs-realtime
                    entityType: trip-update
                    staticFeedRef: schedules
                    url: https://example.invalid/TripUpdates
                    proposedRefreshSeconds: 60
                    proposedMaxAgeSeconds: 30
                    capabilities: [trip-updates]
        """).byteInputStream(), "max-age.yaml") }
            .isInstanceOf(RegionManifestValidationException::class.java)
            .hasMessageContaining("proposedMaxAgeSeconds")
    }

    @Test
    fun `rejects overlapping feeds both enabled in live mode`() {
        assertThatThrownBy { loader.load(baseManifest("""
                  - id: schedules
                    type: gtfs-schedule
                    url: https://example.invalid/gtfs-all.zip
                    enabledInLiveMode: true  # pragma: allowlist secret
                    proposedRefreshSeconds: 3600
                    capabilities: [schedules]
                  - id: schedules-rt
                    type: gtfs-schedule
                    url: https://example.invalid/gtfs-rt.zip
                    enabledInLiveMode: true  # pragma: allowlist secret
                    proposedRefreshSeconds: 3600
                    overlaps: [schedules]
                    capabilities: [schedules]
        """).byteInputStream(), "overlap-live.yaml") }
            .isInstanceOf(RegionManifestValidationException::class.java)
            .hasMessageContaining("overlapping")
    }

    @Test
    fun `allows overlapping schedule feeds when secondary is live-disabled`() {
        val manifest = loader.load(baseManifest("""
                  - id: schedules
                    type: gtfs-schedule
                    url: https://example.invalid/gtfs-all.zip
                    enabledInLiveMode: true  # pragma: allowlist secret
                    proposedRefreshSeconds: 3600
                    capabilities: [schedules]
                  - id: schedules-rt
                    type: gtfs-schedule
                    url: https://example.invalid/gtfs-rt.zip
                    enabledInLiveMode: false  # pragma: allowlist secret
                    proposedRefreshSeconds: 3600
                    overlaps: [schedules]
                    capabilities: [schedules]
        """).byteInputStream(), "overlap-ok.yaml")
        assertThat(manifest.providers.single().feeds).hasSize(2)
        assertThat(manifest.providers.single().feeds.single { it.id == "schedules-rt" }.overlaps)
            .containsExactly("schedules")
    }

    @Test
    fun `rejects enabled provider without attribution`() {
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
                licenseStatus: unverified
                enabled: true
                feeds: []
            """.trimIndent()
        assertThatThrownBy { loader.load(yaml.byteInputStream(), "no-attr.yaml") }
            .isInstanceOf(RegionManifestValidationException::class.java)
            .hasMessageContaining("attribution")
    }

    @Test
    fun `rejects https url with embedded credentials`() {
        assertThatThrownBy { loader.load(baseManifest("""
                  - id: schedules
                    type: gtfs-schedule
                    url: https://user:pass@example.invalid/gtfs.zip
                    proposedRefreshSeconds: 3600
                    capabilities: [schedules]
        """).byteInputStream(), "creds.yaml") }
            .isInstanceOf(RegionManifestValidationException::class.java)
            .hasMessageContaining("credentials")
    }

    private fun baseManifest(feedsYaml: String): String =
        """
        schemaVersion: 1
        region:
          id: zz
          countryCode: ZZ
          name: Test
          timeZone: UTC
          locales: [en]
          currency: USD
          coveragePolicy: test
        providers:
          - id: zz.test
            name: Test Provider
            attribution: "Test attribution"
            licenseStatus: synthetic-unverified
            enabled: true
            feeds:
        $feedsYaml
        """.trimIndent()
}
