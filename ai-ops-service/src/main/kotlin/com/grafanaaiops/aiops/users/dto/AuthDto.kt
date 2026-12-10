package com.grafanaaiops.aiops.users.dto

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

class LoginRequest(
    @field:NotBlank
    @field:Size(max = 100)
    val username: String,

    @field:NotBlank
    @field:Size(max = 72)
    val password: String
)

data class AuthResponse(
    val token: String,
    val expiresIn: Long,
    val user: UserResponse,
    val tokenType: String = "Bearer"
)
