package com.grafanaaiops.aiops.chat.conversation.dto

import com.grafanaaiops.aiops.chat.conversation.enum.MessageRole
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import java.time.Instant
import java.util.UUID

data class CreateAiConversationRequest(
    @field:NotBlank
    val message: String,
    val mcpServerId: UUID? = null
)

data class UpdateAiConversationRequest(
    @field:NotBlank
    @field:Size(max = 255)
    val title: String
)

data class AiConversationResponse(
    val id: UUID,
    val userId: UUID,
    val title: String,
    val createdAt: Instant?,
    val updatedAt: Instant?,
    val mcpServerId: UUID?
)

data class AiMessageResponse(
    val role: MessageRole,
    val content: String,
    val mcpServerId: UUID?
)