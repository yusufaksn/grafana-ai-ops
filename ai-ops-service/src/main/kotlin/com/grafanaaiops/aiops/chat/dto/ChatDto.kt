package com.grafanaaiops.aiops.chat.dto

import jakarta.validation.constraints.NotBlank
import java.util.UUID

data class ChatRequest(
    val modelId: UUID,

    @field:NotBlank
    val message: String
)

data class ChatResponse(
    val response: String
)