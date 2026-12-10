package com.grafanaaiops.aiops.users.api

import com.grafanaaiops.aiops.common.dto.ApiResponse
import com.grafanaaiops.aiops.users.dto.AuthResponse
import com.grafanaaiops.aiops.users.dto.LoginRequest
import com.grafanaaiops.aiops.users.service.AuthService
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/auth")
class AuthController(
    private val authService: AuthService
) {
    @PostMapping("/login")
    fun login(
        @Valid @RequestBody request: LoginRequest
    ): ResponseEntity<ApiResponse<AuthResponse>> {
        return ResponseEntity.ok(
            ApiResponse(
                data = authService.login(request),
                message = "Login successful",
                status = HttpStatus.OK.value()
            )
        )
    }
}
