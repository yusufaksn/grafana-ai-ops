package com.grafanaaiops.aiops.users.service

import com.grafanaaiops.aiops.users.dto.AuthResponse
import com.grafanaaiops.aiops.users.dto.LoginRequest

interface AuthService {
    fun login(request: LoginRequest): AuthResponse
}
