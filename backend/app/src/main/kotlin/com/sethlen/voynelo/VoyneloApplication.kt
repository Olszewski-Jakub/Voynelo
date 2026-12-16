package com.sethlen.voynelo // pragma: allowlist secret

import com.sethlen.voynelo.config.VoyneloProperties // pragma: allowlist secret
import com.sethlen.voynelo.routing.OpenTripPlannerProperties // pragma: allowlist secret
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.boot.runApplication

@SpringBootApplication(scanBasePackages = ["com.sethlen.voynelo"]) // pragma: allowlist secret
@EnableConfigurationProperties(VoyneloProperties::class, OpenTripPlannerProperties::class) // pragma: allowlist secret
class VoyneloApplication // pragma: allowlist secret

fun main(args: Array<String>) {
    runApplication<VoyneloApplication>(*args) // pragma: allowlist secret
}
