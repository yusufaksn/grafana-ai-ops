package com.grafanaaiops.aiops.common.config

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.data.domain.AuditorAware
import org.springframework.data.jpa.repository.config.EnableJpaAuditing
import org.springframework.security.authentication.AnonymousAuthenticationToken
import org.springframework.security.core.context.SecurityContextHolder
import java.util.Optional
import java.util.UUID

@Configuration
@EnableJpaAuditing(
    auditorAwareRef = "auditorProvider",
    modifyOnCreate = false
)
class JpaAuditingConfig {

    @Bean
    fun auditorProvider(): AuditorAware<UUID> {
        return AuditorAware {
            val authentication =
                SecurityContextHolder.getContext().authentication

            if (
                authentication == null ||
                !authentication.isAuthenticated ||
                authentication is AnonymousAuthenticationToken
            ) {
                Optional.empty<UUID>()
            } else {
                Optional.of(UUID.fromString(authentication.name))
            }
        }
    }
}