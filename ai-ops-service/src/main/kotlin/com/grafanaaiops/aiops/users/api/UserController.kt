package com.grafanaaiops.aiops.users.api

import com.grafanaaiops.aiops.common.dto.ApiResponse
import com.grafanaaiops.aiops.users.dto.CreateUserRequest
import com.grafanaaiops.aiops.users.dto.UpdateUserRequest
import com.grafanaaiops.aiops.users.dto.UserResponse
import com.grafanaaiops.aiops.users.service.UserService
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.*
import java.util.UUID

@RestController
@RequestMapping("/api/users")
@PreAuthorize("hasRole('ADMIN')")
class UserController(
    private val userService: UserService
) {

    @PostMapping
    fun saveUser(
        @Valid @RequestBody request: CreateUserRequest
    ): ResponseEntity<ApiResponse<UserResponse>> {
        return ResponseEntity.status(HttpStatus.CREATED).body(
            ApiResponse(
                data = userService.saveUser(request),
                message = "User created successfully",
                status = HttpStatus.CREATED.value()
            )
        )
    }

    @PatchMapping("/{id}")
    fun updateUser(
        @PathVariable id: UUID,
        @Valid @RequestBody request: UpdateUserRequest
    ): ResponseEntity<ApiResponse<UserResponse>> {
        return ResponseEntity.ok(
            ApiResponse(
                data = userService.updateUser(id, request),
                message = "User updated successfully",
                status = HttpStatus.OK.value()
            )
        )
    }

    @GetMapping
    fun findAll(): ResponseEntity<ApiResponse<List<UserResponse>>> {
        return ResponseEntity.ok(
            ApiResponse(
                data = userService.findAll(),
                status = HttpStatus.OK.value()
            )
        )
    }

    @DeleteMapping("/{id}")
    fun deleteById(
        @PathVariable id: UUID
    ): ResponseEntity<ApiResponse<Unit>> {
        userService.deleteById(id)

        return ResponseEntity.ok(
            ApiResponse<Unit>(
                data = null,
                message = "User deleted successfully",
                status = HttpStatus.OK.value()
            )
        )
    }
}