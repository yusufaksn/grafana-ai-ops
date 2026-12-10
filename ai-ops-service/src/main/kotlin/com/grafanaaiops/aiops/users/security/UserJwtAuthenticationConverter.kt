package com.grafanaaiops.aiops.users.security

import com.grafanaaiops.aiops.users.repository.UserRepository
import org.springframework.core.convert.converter.Converter
import org.springframework.security.authentication.AbstractAuthenticationToken
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken
import org.springframework.stereotype.Component
import java.util.UUID

@Component
class UserJwtAuthenticationConverter(
    private val userRepository: UserRepository
) : Converter<Jwt, AbstractAuthenticationToken> {

    override fun convert(jwt: Jwt): AbstractAuthenticationToken {
        val subject = jwt.subject
            ?: throw InvalidBearerTokenException("Invalid token subject")

        val userId = try {
            UUID.fromString(subject)
        } catch (_: IllegalArgumentException) {
            throw InvalidBearerTokenException("Invalid token subject")
        }

        // No pessimistic write lock is required for authenticating a request.
        val user = userRepository.findById(userId).orElse(null)
            ?: throw InvalidBearerTokenException("User is not active")

        if (!user.enabled || user.deletedAt != null) {
            throw InvalidBearerTokenException("User is not active")
        }

        val authorities = listOf(SimpleGrantedAuthority("ROLE_${user.role.name}"))

        return JwtAuthenticationToken(jwt, authorities, userId.toString())
    }
}
