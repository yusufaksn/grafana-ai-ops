package com.grafanaaiops.aiops.users.security

import org.springframework.beans.factory.annotation.Value
import org.springframework.security.oauth2.jose.jws.MacAlgorithm
import org.springframework.security.oauth2.jwt.JwsHeader
import org.springframework.security.oauth2.jwt.JwtClaimsSet
import org.springframework.security.oauth2.jwt.JwtEncoder
import org.springframework.security.oauth2.jwt.JwtEncoderParameters
import org.springframework.stereotype.Service
import java.time.Instant
import java.util.UUID

@Service
class JwtService(
    private val jwtEncoder: JwtEncoder,

    @Value("\${JWT_ISSUER:grafana-ai-ops}")
    private val issuer: String,

    @Value("\${JWT_EXPIRATION_SECONDS:3600}")
    val expirationSeconds: Long
) {
    init {
        require(expirationSeconds > 0) { "JWT_EXPIRATION_SECONDS must be positive" }
    }

    fun generateToken(userId: UUID): String {
        val now = Instant.now()

        val claims = JwtClaimsSet.builder()
            .issuer(issuer)
            .subject(userId.toString())
            .issuedAt(now)
            .expiresAt(now.plusSeconds(expirationSeconds))
            .id(UUID.randomUUID().toString())
            .build()

        val header = JwsHeader.with(MacAlgorithm.HS256).build()

        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).tokenValue
    }
}
