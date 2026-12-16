package com.sethlen.voynelo.config // pragma: allowlist secret

import com.sethlen.voynelo.registry.NoOpVehicleHistoryRecorder // pragma: allowlist secret
import com.sethlen.voynelo.registry.VehicleHistoryRecorder // pragma: allowlist secret
import org.slf4j.LoggerFactory
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.core.annotation.Order
import org.springframework.stereotype.Component

@Configuration
class VehicleHistoryConfiguration {
    @Bean
    @ConditionalOnProperty(
        prefix = "voynelo.vehicle-history", // pragma: allowlist secret
        name = ["enabled"],
        havingValue = "false", // pragma: allowlist secret
    )
    fun noOpVehicleHistoryRecorder(): VehicleHistoryRecorder = NoOpVehicleHistoryRecorder()
}

@Component
@Order(260)
@ConditionalOnProperty(
    prefix = "voynelo.vehicle-history", // pragma: allowlist secret
    name = ["purge-on-startup"],
    havingValue = "true",
    matchIfMissing = true,
)
class VehicleHistoryPurgeRunner(
    private val properties: VoyneloProperties, // pragma: allowlist secret
    private val recorder: VehicleHistoryRecorder,
) : ApplicationRunner {
    private val log = LoggerFactory.getLogger(javaClass)

    override fun run(args: ApplicationArguments) {
        if (!properties.vehicleHistory.enabled) return
        val days = properties.vehicleHistory.retentionDays
        val deleted = recorder.purgeOlderThanDays(days)
        log.info("Vehicle observation history purge retentionDays={} deleted={}", days, deleted)
    }
}
