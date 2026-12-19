package com.sethlen.voynelo.ingestion // pragma: allowlist secret

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable
import java.nio.file.Files
import java.nio.file.Path

/**
 * Opt-in probe: opens a locally downloaded TFI GTFS ZIP. Default CI skips this.
 * Not a live National Transport HTTP call and not a substitute for NTA_API_KEY auth.
 */
@EnabledIfEnvironmentVariable(named = "VOYNELO_PROBE_GTFS_ZIP", matches = ".+") // pragma: allowlist secret
class IrelandGtfsPackProbeTest { // pragma: allowlist secret
    @Test
    fun `opens measured Ireland GTFS zip under default bounds`() {
        val raw = System.getenv("VOYNELO_PROBE_GTFS_ZIP")?.trim().orEmpty() // pragma: allowlist secret
        assumeTrue(raw.isNotEmpty(), "VOYNELO_PROBE_GTFS_ZIP unset") // pragma: allowlist secret
        val zip = Path.of(raw).toAbsolutePath().normalize()
        assumeTrue(Files.isRegularFile(zip), "probe zip missing")

        val source = GtfsFeedSource(trustedRoots = listOf(zip.parent))
        val tables = source.open(zip.toString())
        assertThat(tables.tableNames).contains("stops.txt", "routes.txt", "trips.txt", "stop_times.txt")
        var stopTimesBytes = 0L
        tables.openTable("stop_times.txt")!!.use { input ->
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                stopTimesBytes += read
            }
        }
        assertThat(stopTimesBytes).isGreaterThan(64L * 1024L * 1024L)
    }
}
