package com.grafanaaiops.aiops.chat.dto

import com.grafanaaiops.aiops.chat.model.AiSystemPromptEntity
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size
import java.time.Instant
import java.util.UUID

data class AiSystemPromptResponse(
    val id: UUID,
    val name: String,
    val description: String?,
    val content: String,
    val enabled: Boolean,
    val isDefault: Boolean,
    val createdAt: Instant,
    val createdBy: UUID?,
    val updatedAt: Instant?,
    val updatedBy: UUID?
) {
    companion object {
        fun from(entity: AiSystemPromptEntity) =
            AiSystemPromptResponse(
                id = entity.id!!,
                name = entity.name,
                description = entity.description,
                content = entity.content,
                enabled = entity.enabled,
                isDefault = entity.isDefault,
                createdAt = entity.createdAt!!,
                createdBy = entity.createdBy,
                updatedAt = entity.updatedAt,
                updatedBy = entity.updatedBy
            )
    }
}

data class CreateAiSystemPromptRequest(

    @field:NotBlank
    @field:Size(max = 150)
    val name: String,

    val description: String? = null,

    @field:NotBlank
    val content: String,

    val enabled: Boolean = true,

    val isDefault: Boolean = false

) {
    fun toEntity() = AiSystemPromptEntity(
        name = name.trim(),
        description = description,
        content = content,
        enabled = enabled,
        isDefault = isDefault
    )
}

data class UpdateAiSystemPromptRequest(

    @field:Size(min = 1, max = 150)
    @field:Pattern(regexp = "(?s).*\\S.*")
    val name: String? = null,

    val description: String? = null,

    @field:Pattern(regexp = "(?s).*\\S.*")
    val content: String? = null,

    val enabled: Boolean? = null,

    val isDefault: Boolean? = null

) {
    fun updateEntity(
        entity: AiSystemPromptEntity
    ): AiSystemPromptEntity {

        name?.let { entity.name = it.trim() }
        description?.let {
            entity.description = it.takeIf { value ->
                value.isNotBlank()
            }
        }
        content?.let { entity.content = it }
        enabled?.let { entity.enabled = it }
        isDefault?.let { entity.isDefault = it }

        return entity
    }
}