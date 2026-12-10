package com.grafanaaiops.aiops.users.service

import com.grafanaaiops.aiops.users.dto.CreateUserRequest
import com.grafanaaiops.aiops.users.dto.UpdateUserRequest
import com.grafanaaiops.aiops.users.dto.UserResponse
import java.util.UUID

interface UserService {

    fun saveUser(request: CreateUserRequest): UserResponse

    fun updateUser(id: UUID, request: UpdateUserRequest): UserResponse

    fun findAll(): List<UserResponse>

    fun deleteById(id: UUID)
}