package com.grafanaaiops.aiops.users.dto

import com.grafanaaiops.aiops.users.enum.UserRole
import com.grafanaaiops.aiops.users.model.UserEntity
import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size
import java.time.Instant
import java.util.UUID

data class UserResponse(
    val id: UUID,
    val username: String,
    val email: String,
    val firstName: String,
    val lastName: String,
    val role: UserRole,
    val enabled: Boolean,
    val createdAt: Instant?,
    val createdBy: UUID?,
    val updatedAt: Instant?,
    val updatedBy: UUID?,
    val deletedAt: Instant?,
    val deletedBy: UUID?
) {
    companion object {
        fun from(entity: UserEntity) =
            UserResponse(
                id = requireNotNull(entity.id),
                username = entity.username,
                email = entity.email,
                firstName = entity.firstName,
                lastName = entity.lastName,
                role = entity.role,
                enabled = entity.enabled,
                createdAt = entity.createdAt,
                createdBy = entity.createdBy,
                updatedAt = entity.updatedAt,
                updatedBy = entity.updatedBy,
                deletedAt = entity.deletedAt,
                deletedBy = entity.deletedBy
            )
    }
}

data class CreateUserRequest(

    @field:NotBlank
    @field:Size(max = 100)
    val username: String,

    @field:NotBlank
    @field:Email
    @field:Size(max = 255)
    val email: String,

    @field:NotBlank
    @field:Size(min = 8, max = 72)
    val password: String,

    @field:NotBlank
    @field:Size(max = 100)
    val firstName: String,

    @field:NotBlank
    @field:Size(max = 100)
    val lastName: String,

    val role: UserRole = UserRole.USER,

    val enabled: Boolean = true

) {
    fun toEntity(encodedPassword: String) = UserEntity(
        username = username,
        email = email,
        password = encodedPassword,
        firstName = firstName,
        lastName = lastName,
        role = role,
        enabled = enabled
    )
}

data class UpdateUserRequest(

    @field:Size(min = 1, max = 100)
    @field:Pattern(regexp = "(?s).*\\S.*")
    val username: String? = null,

    @field:Email
    @field:Size(min = 1, max = 255)
    @field:Pattern(regexp = "(?s).*\\S.*")
    val email: String? = null,

    @field:Size(min = 8, max = 72)
    @field:Pattern(regexp = "(?s).*\\S.*")
    val password: String? = null,

    @field:Size(min = 1, max = 100)
    @field:Pattern(regexp = "(?s).*\\S.*")
    val firstName: String? = null,

    @field:Size(min = 1, max = 100)
    @field:Pattern(regexp = "(?s).*\\S.*")
    val lastName: String? = null,

    val role: UserRole? = null,

    val enabled: Boolean? = null

) {
    fun updateEntity(
        entity: UserEntity,
        encodedPassword: String? = null
    ): UserEntity {
        username?.let { entity.username = it }
        email?.let { entity.email = it }
        encodedPassword?.let { entity.password = it }
        firstName?.let { entity.firstName = it }
        lastName?.let { entity.lastName = it }
        role?.let { entity.role = it }
        enabled?.let { entity.enabled = it }

        return entity
    }
}