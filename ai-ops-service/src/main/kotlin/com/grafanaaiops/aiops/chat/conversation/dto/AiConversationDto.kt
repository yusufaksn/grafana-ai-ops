package com.grafanaaiops.aiops.chat.conversation.dto

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import reactor.core.publisher.Flux
import java.time.Instant
import java.util.UUID

data class CreateAiConversationRequest(
    @field:NotBlank
    val message: String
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
    val updatedAt: Instant?
)