package com.grafanaaiops.aiops.chat.service

import com.grafanaaiops.aiops.chat.dto.AiChatResult
import com.grafanaaiops.aiops.chat.dto.AiChatStreamResult
import java.util.UUID

interface AiOpsChatService {

    fun chat(
        modelId: UUID,
        message: String,
        conversationId: UUID? = null,
        mcpServerId: UUID? = null
    ): AiChatResult

    fun stream(
        modelId: UUID,
        message: String,
        conversationId: UUID? = null,
        mcpServerId: UUID? = null
    ): AiChatStreamResult
}