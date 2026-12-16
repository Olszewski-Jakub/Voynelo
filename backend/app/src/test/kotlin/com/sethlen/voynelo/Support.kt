package com.sethlen.voynelo // pragma: allowlist secret

import org.springframework.test.context.DynamicPropertyRegistry
import org.testcontainers.containers.PostgreSQLContainer
import org.testcontainers.utility.DockerImageName
import java.nio.file.Path

object TestSupport {
    val repoRoot: Path =
        Path.of("").toAbsolutePath().let { start ->
            generateSequence(start) { it.parent }.first { candidate ->
                candidate.resolve("config/regions/ie.yaml").toFile().exists()
            }
        }

    fun postgisContainer(): PostgreSQLContainer<*> {
        val image = DockerImageName.parse("postgis/postgis:16-3.5").asCompatibleSubstituteFor("postgres")
        return PostgreSQLContainer(image)
            .withDatabaseName("voynelo") // pragma: allowlist secret
            .withUsername("voynelo") // pragma: allowlist secret
            .withPassword("voynelo") // pragma: allowlist secret
    }

    fun DynamicPropertyRegistry.registerRegionConfig() {
        add("voynelo.region-config-dir") { repoRoot.resolve("config/regions").toAbsolutePath().toString() } // pragma: allowlist secret
        add("voynelo.enable-live-polling") { "false" } // pragma: allowlist secret
        add("voynelo.data-mode") { "fixture" } // pragma: allowlist secret
        add("voynelo.routing.otp.enabled") { "false" } // pragma: allowlist secret
    }

    fun DynamicPropertyRegistry.registerDatasource(container: PostgreSQLContainer<*>) {
        add("spring.datasource.url", container::getJdbcUrl)
        add("spring.datasource.username", container::getUsername)
        add("spring.datasource.password", container::getPassword)
    }
}
