package com.sethlen.voynelo.config // pragma: allowlist secret

import io.swagger.v3.oas.models.OpenAPI
import io.swagger.v3.oas.models.info.Contact
import io.swagger.v3.oas.models.info.Info
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
class OpenApiConfiguration {
    @Bean
    fun openAPI(): OpenAPI =
        OpenAPI()
            .info(
                Info()
                    .title("Voynelo API") // pragma: allowlist secret
                    .description("Ireland MVP public transport API. Phase 0 exposes coverage and capabilities only.")
                    .version("v1")
                    .contact(Contact().name("Sethlen")),
            )
}
