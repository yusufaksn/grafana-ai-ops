package com.grafanaaiops.aiops.chat.dto

import com.grafanaaiops.aiops.chat.model.AiModelEntity
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size
import java.time.Instant
import java.util.UUID

data class AiModelResponse(
    val id: UUID,
    val providerId: UUID,
    val name: String,
    val displayName: String,
    val enabled: Boolean,
    val isDefault: Boolean,
    val createdAt: Instant,
    val createdBy: UUID?,
    val updatedAt: Instant?,
    val updatedBy: UUID?
) {
    companion object {
        fun from(entity: AiModelEntity) =
            AiModelResponse(
                id = entity.id!!,
                providerId = entity.providerId,
                name = entity.name,
                displayName = entity.displayName,
                enabled = entity.enabled,
                isDefault = entity.isDefault,
                createdAt = entity.createdAt!!,
                createdBy = entity.createdBy,
                updatedAt = entity.updatedAt,
                updatedBy = entity.updatedBy
            )
    }
}

data class CreateAiModelRequest(

    val providerId: UUID,

    @field:NotBlank
    @field:Size(max = 150)
    val name: String,

    @field:NotBlank
    @field:Size(max = 150)
    val displayName: String,

    val enabled: Boolean = true,

    val isDefault: Boolean = false

) {
    fun toEntity() = AiModelEntity(
        providerId = providerId,
        name = name,
        displayName = displayName,
        enabled = enabled,
        isDefault = isDefault
    )
}

data class UpdateAiModelRequest(

    val providerId: UUID? = null,

    @field:Size(min = 1, max = 150)
    @field:Pattern(regexp = "(?s).*\\S.*")
    val name: String? = null,

    @field:Size(min = 1, max = 150)
    @field:Pattern(regexp = "(?s).*\\S.*")
    val displayName: String? = null,

    val enabled: Boolean? = null,

    val isDefault: Boolean? = null

) {
    fun updateEntity(
        entity: AiModelEntity
    ): AiModelEntity {
        providerId?.let { entity.providerId = it }
        name?.let { entity.name = it }
        displayName?.let { entity.displayName = it }
        enabled?.let { entity.enabled = it }
        isDefault?.let { entity.isDefault = it }

        return entity
    }
}