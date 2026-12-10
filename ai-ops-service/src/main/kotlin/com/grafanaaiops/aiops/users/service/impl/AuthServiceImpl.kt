package com.grafanaaiops.aiops.users.service.impl

import com.grafanaaiops.aiops.users.dto.AuthResponse
import com.grafanaaiops.aiops.users.dto.LoginRequest
import com.grafanaaiops.aiops.users.dto.UserResponse
import com.grafanaaiops.aiops.users.repository.UserRepository
import com.grafanaaiops.aiops.users.security.JwtService
import com.grafanaaiops.aiops.users.service.AuthService
import org.springframework.http.HttpStatus
import org.springframework.security.authentication.AccountStatusException
import org.springframework.security.authentication.AuthenticationManager
import org.springframework.security.authentication.BadCredentialsException
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.userdetails.UsernameNotFoundException
import org.springframework.stereotype.Service
import org.springframework.web.server.ResponseStatusException

@Service
class AuthServiceImpl(
    private val authenticationManager: AuthenticationManager,
    private val userRepository: UserRepository,
    private val jwtService: JwtService
) : AuthService {

    override fun login(request: LoginRequest): AuthResponse {
        if (request.password.toByteArray(Charsets.UTF_8).size > 72) {
            throw invalidCredentials()
        }

        try {
            authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(
                    request.username,
                    request.password
                )
            )
        } catch (_: BadCredentialsException) {
            throw invalidCredentials()
        } catch (_: AccountStatusException) {
            throw invalidCredentials()
        } catch (_: UsernameNotFoundException) {
            throw invalidCredentials()
        }

        val user = userRepository.findByUsernameAndDeletedAtIsNull(request.username)
            ?: throw invalidCredentials()

        if (!user.enabled) {
            throw invalidCredentials()
        }

        return AuthResponse(
            token = jwtService.generateToken(checkNotNull(user.id)),
            expiresIn = jwtService.expirationSeconds,
            user = UserResponse.from(user)
        )
    }

    private fun invalidCredentials() = ResponseStatusException(
        HttpStatus.UNAUTHORIZED,
        "Invalid username or password"
    )
}
