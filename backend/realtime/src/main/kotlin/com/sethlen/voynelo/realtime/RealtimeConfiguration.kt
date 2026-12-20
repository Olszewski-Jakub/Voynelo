package com.sethlen.voynelo.realtime // pragma: allowlist secret

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.time.Clock

@Configuration
class RealtimeConfiguration {
    @Bean
    @ConditionalOnMissingBean(GtfsRtFeedParser::class)
    fun gtfsRtFeedParser(clock: Clock): GtfsRtFeedParser = GtfsRtFeedParser(clock)

    @Bean
    @ConditionalOnMissingBean(RealtimeProviderScope::class)
    fun realtimeProviderScope(): RealtimeProviderScope = RealtimeProviderScope { emptyList() }
}
