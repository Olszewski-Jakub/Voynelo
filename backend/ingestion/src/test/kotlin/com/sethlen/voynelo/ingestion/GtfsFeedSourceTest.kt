package com.sethlen.voynelo.ingestion // pragma: allowlist secret

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class GtfsFeedSourceTest {
    @TempDir
    lateinit var tempDir: Path

    @Test
    fun `rejects remote http urls`() {
        val root = tempDir.resolve("fixtures") // pragma: allowlist secret
        Files.createDirectories(root)
        val source = GtfsFeedSource(listOf(root), maxZipBytes = 1024)

        assertThatThrownBy { source.resolveLocalPath("https://example.invalid/gtfs.zip") }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessageContaining("Remote GTFS URLs")
    }

    @Test
    fun `rejects paths outside trusted roots`() {
        val root = tempDir.resolve("fixtures") // pragma: allowlist secret
        Files.createDirectories(root)
        val outside = tempDir.resolve("outside/agency.txt")
        Files.createDirectories(outside.parent)
        Files.writeString(outside, "agency_id,agency_name\n")
        val source = GtfsFeedSource(listOf(root), maxZipBytes = 1024)

        assertThatThrownBy { source.resolveLocalPath(outside.toString()) }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessageContaining("outside trusted roots")
    }

    @Test
    fun `rejects symbolic link feed path`() {
        val root = tempDir.resolve("fixtures") // pragma: allowlist secret
        Files.createDirectories(root)
        val real = tempDir.resolve("outside/secret.txt")
        Files.createDirectories(real.parent)
        Files.writeString(real, "secret")
        val link = root.resolve("escape.txt")
        Files.createSymbolicLink(link, real)
        val source = GtfsFeedSource(listOf(root), maxZipBytes = 1024)

        assertThatThrownBy { source.resolveLocalPath(link.toString()) }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessageContaining("symbolic link")
    }

    @Test
    fun `opens directory under trusted root`() {
        val root = tempDir.resolve("fixtures") // pragma: allowlist secret
        val gtfs = root.resolve("aurora")
        Files.createDirectories(gtfs)
        Files.writeString(gtfs.resolve("agency.txt"), "agency_id,agency_name\na,Aurora\n")
        Files.writeString(gtfs.resolve("stops.txt"), "stop_id,stop_name\ns1,Harbour\n")
        val source = GtfsFeedSource(listOf(root), maxZipBytes = 64 * 1024)

        val tables = source.open(gtfs.toString())
        assertThat(tables.tableNames).contains("agency.txt", "stops.txt")
        assertThat(tables.contentHash).isNotBlank()
    }

    @Test
    fun `rejects zip archive whose file size exceeds bound`() {
        val root = tempDir.resolve("fixtures") // pragma: allowlist secret
        Files.createDirectories(root)
        val zipPath = root.resolve("huge.zip")
        Files.write(zipPath, ByteArray(2048) { 1 })
        val source = GtfsFeedSource(listOf(root), maxZipBytes = 1024)

        assertThatThrownBy { source.open(zipPath.toString()) }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessageContaining("exceeds size bound")
    }

    @Test
    fun `rejects zip entry whose uncompressed size exceeds bound`() {
        val root = tempDir.resolve("fixtures") // pragma: allowlist secret
        Files.createDirectories(root)
        val zipPath = root.resolve("bomb.zip")
        // Highly compressible payload: archive stays small, uncompressed exceeds bound.
        writeZip(
            zipPath,
            mapOf("agency.txt" to "a".repeat(8 * 1024)),
        )
        val source =
            GtfsFeedSource(
                listOf(root),
                maxZipBytes = 1024,
                maxUncompressedEntryBytes = 1024,
                maxUncompressedTotalBytes = 1024,
            )

        assertThatThrownBy { source.open(zipPath.toString()) }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessageContaining("exceeds size bound")
    }

    @Test
    fun `default bounds cover measured Ireland GTFS pack sizes`() {
        assertThat(GtfsFeedSource.DEFAULT_MAX_ZIP_BYTES).isGreaterThan(161_406_568L)
        assertThat(GtfsFeedSource.DEFAULT_MAX_UNCOMPRESSED_ENTRY_BYTES).isGreaterThan(589_214_583L)
        assertThat(GtfsFeedSource.DEFAULT_MAX_UNCOMPRESSED_TOTAL_BYTES).isGreaterThan(922_517_678L)
        assertThat(LiveScheduleHttpFetcher.DEFAULT_MAX_BYTES).isGreaterThan(161_406_568L)
    }

    @Test
    fun `accepts small zip under bound`() {
        val root = tempDir.resolve("fixtures") // pragma: allowlist secret
        Files.createDirectories(root)
        val zipPath = root.resolve("ok.zip")
        writeZip(zipPath, mapOf("agency.txt" to "agency_id,agency_name\na,A\n"))
        val source = GtfsFeedSource(listOf(root), maxZipBytes = 64 * 1024)

        val tables = source.open(zipPath.toString())
        assertThat(tables.tableNames).contains("agency.txt")
    }


    @Test
    fun `default trusted roots include live-cache`() {
        val roots = GtfsFeedSource.defaultTrustedRoots(tempDir)
        assertThat(roots.any { it.endsWith(Path.of("data/live-cache")) }).isTrue()
    }

    private fun writeZip(
        zipPath: Path,
        entries: Map<String, String>,
    ) {
        ZipOutputStream(Files.newOutputStream(zipPath)).use { zip ->
            entries.forEach { (name, content) ->
                val bytes = content.toByteArray(StandardCharsets.UTF_8)
                zip.putNextEntry(ZipEntry(name))
                zip.write(bytes)
                zip.closeEntry()
            }
        }
    }
}
