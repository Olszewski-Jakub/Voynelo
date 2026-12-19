package com.sethlen.voynelo.ingestion // pragma: allowlist secret

import com.sun.net.httpserver.HttpServer
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.net.InetSocketAddress
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.util.UUID
import java.util.concurrent.Executors
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class LiveScheduleOneShotImporterTest {
    @TempDir
    lateinit var tempDir: Path

    private lateinit var server: HttpServer
    private var port: Int = 0
    private lateinit var zipBytes: ByteArray
    private val imported = mutableListOf<GtfsImportRequest>()

    @BeforeEach
    fun startServer() {
        zipBytes = gtfsZip()
        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.executor = Executors.newCachedThreadPool()
        server.createContext("/GTFS_All.zip") { exchange ->
            exchange.sendResponseHeaders(200, zipBytes.size.toLong())
            exchange.responseBody.use { it.write(zipBytes) }
        }
        server.createContext("/not-zip") { exchange ->
            val body = "not-a-zip".toByteArray()
            exchange.sendResponseHeaders(200, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }
        server.start()
        port = server.address.port
    }

    @AfterEach
    fun stopServer() {
        server.stop(0)
    }

    private fun importer(env: Map<String, String>): LiveScheduleOneShotImporter {
        val fetcher =
            LiveScheduleHttpFetcher(
                livePollingEnabled = true, // pragma: allowlist secret
                allowedHosts = setOf("127.0.0.1"),
                permitHttpHosts = setOf("127.0.0.1"),
            )
        return LiveScheduleOneShotImporter(
            fetcher = fetcher,
            cacheDir = tempDir.resolve("live-cache"),
            importSnapshot = { req ->
                imported += req
                GtfsImportResult(
                    snapshotId = UUID.fromString("00000000-0000-0000-0000-000000000001"),
                    status = "PUBLISHED",
                    contentHash = "abc",
                    stats = mapOf("stops" to 1),
                )
            },
            getenv = { env[it] },
        )
    }

    @Test
    fun `skips when secret env missing`() {
        val outcome =
            importer(emptyMap()).importOne(
                LiveScheduleOneShotImporter.Target(
                    providerId = "ie.nta",
                    feedId = "schedules",
                    url = "http://127.0.0.1:$port/GTFS_All.zip",
                ),
            )
        assertThat(outcome.status).isEqualTo(LiveScheduleOneShotImporter.Status.SKIPPED_MISSING_KEY)
        assertThat(imported).isEmpty()
    }

    @Test
    fun `downloads zip into cache and imports local path`() {
        val cache = tempDir.resolve("live-cache")
        val outcome =
            importer(mapOf("NTA_API_KEY" to "test-key")).importOne(
                LiveScheduleOneShotImporter.Target(
                    providerId = "ie.nta",
                    feedId = "schedules",
                    url = "http://127.0.0.1:$port/GTFS_All.zip",
                ),
            )
        assertThat(outcome.status).isEqualTo(LiveScheduleOneShotImporter.Status.LOADED)
        assertThat(imported).hasSize(1)
        val written = cache.resolve("ie.nta_schedules.zip")
        assertThat(written).exists()
        assertThat(imported.single().sourceUriOrPath).isEqualTo(written.toAbsolutePath().normalize().toString())
        val tables = GtfsFeedSource(listOf(cache)).open(written.toString())
        assertThat(tables.tableNames).contains("agency.txt")
    }

    @Test
    fun `fails closed when payload is not a zip`() {
        val outcome =
            importer(mapOf("NTA_API_KEY" to "test-key")).importOne(
                LiveScheduleOneShotImporter.Target(
                    providerId = "ie.nta",
                    feedId = "schedules",
                    url = "http://127.0.0.1:$port/not-zip",
                ),
            )
        assertThat(outcome.status).isEqualTo(LiveScheduleOneShotImporter.Status.FAILED)
        assertThat(imported).isEmpty()
    }

    private fun gtfsZip(): ByteArray {
        val buffer = java.io.ByteArrayOutputStream()
        ZipOutputStream(buffer).use { zip ->
            zip.putNextEntry(ZipEntry("agency.txt"))
            zip.write("agency_id,agency_name\nnta,NTA\n".toByteArray(StandardCharsets.UTF_8))
            zip.closeEntry()
        }
        return buffer.toByteArray()
    }
}
