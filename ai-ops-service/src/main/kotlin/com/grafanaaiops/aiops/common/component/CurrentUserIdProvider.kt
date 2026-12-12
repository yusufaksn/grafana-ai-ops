package com.grafanaaiops.aiops.common.component

import org.springframework.http.HttpStatus
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.stereotype.Component
import org.springframework.web.server.ResponseStatusException
import java.util.UUID

@Component
class CurrentUserIdProvider {

    fun getCurrentUserId(): UUID {
        val jwt = SecurityContextHolder.getContext()
            .authentication?.principal as? Jwt
            ?: throw ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "User is not authenticated"
            )

        return UUID.fromString(jwt.subject)
    }
}