package com.grafanaaiops.aiops.chat.dto

import com.grafanaaiops.aiops.chat.model.AiProviderEntity
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size
import java.time.Instant
import java.util.UUID

data class AiProviderResponse(
    val id: UUID,
    val name: String,
    val code: String,
    val enabled: Boolean,
    val apiKeyRef: String?,
    val baseUrlRef: String?,
    val createdAt: Instant,
    val createdBy: UUID?,
    val updatedAt: Instant?,
    val updatedBy: UUID?
) {
    companion object {
        fun from(entity: AiProviderEntity) =
            AiProviderResponse(
                id = entity.id!!,
                name = entity.name,
                code = entity.code,
                enabled = entity.enabled,
                apiKeyRef = entity.apiKeyRef,
                baseUrlRef = entity.baseUrlRef,
                createdAt = entity.createdAt!!,
                createdBy = entity.createdBy,
                updatedAt = entity.updatedAt,
                updatedBy = entity.updatedBy
            )
    }
}

data class CreateAiProviderRequest(

    @field:NotBlank
    @field:Size(max = 100)
    val name: String,

    @field:NotBlank
    @field:Size(max = 50)
    val code: String,

    val enabled: Boolean = true,

    @field:Size(max = 100)
    val apiKeyRef: String? = null,

    @field:Size(max = 100)
    val baseUrlRef: String? = null

) {
    fun toEntity() = AiProviderEntity(
        name = name,
        code = code,
        enabled = enabled,
        apiKeyRef = apiKeyRef?.takeIf { it.isNotBlank() },
        baseUrlRef = baseUrlRef?.takeIf { it.isNotBlank() }
    )
}

data class UpdateAiProviderRequest(

    @field:Size(min = 1, max = 100)
    @field:Pattern(regexp = "(?s).*\\S.*")
    val name: String? = null,

    @field:Size(min = 1, max = 50)
    @field:Pattern(regexp = "(?s).*\\S.*")
    val code: String? = null,

    val enabled: Boolean? = null,

    @field:Size(max = 100)
    val apiKeyRef: String? = null,

    @field:Size(max = 100)
    val baseUrlRef: String? = null

) {
    fun updateEntity(
        entity: AiProviderEntity
    ): AiProviderEntity {
        name?.let { entity.name = it }
        code?.let { entity.code = it }
        enabled?.let { entity.enabled = it }
        apiKeyRef?.let {
            entity.apiKeyRef = it.takeIf { value -> value.isNotBlank() }
        }
        baseUrlRef?.let {
            entity.baseUrlRef = it.takeIf { value -> value.isNotBlank() }
        }

        return entity
    }
}