package com.sethlen.voynelo.config // pragma: allowlist secret

import com.sethlen.voynelo.ingestion.LiveScheduleHttpFetcher // pragma: allowlist secret
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
class LiveScheduleImportConfiguration {
    /** One-shot live HTTPS schedule fetcher; continuous polling is not started by this bean. */
    @Bean
    fun liveScheduleHttpFetcher(properties: VoyneloProperties): LiveScheduleHttpFetcher = // pragma: allowlist secret
        LiveScheduleHttpFetcher(livePollingEnabled = properties.enableLivePolling) // pragma: allowlist secret
}
