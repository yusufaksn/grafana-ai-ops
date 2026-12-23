package com.grafanaaiops.aiops.chat.dto

import jakarta.validation.constraints.NotBlank
import reactor.core.publisher.Flux
import java.util.UUID

data class ChatRequest(
    val modelId: UUID,

    @field:NotBlank
    val message: String,

    val conversationId: UUID? = null,
    val mcpServerId: UUID? = null
)

data class AiChatResult(
    val conversationId: UUID,
    val response: String
)

data class AiChatStreamResult(
    val conversationId: UUID,
    val content: Flux<String>
)