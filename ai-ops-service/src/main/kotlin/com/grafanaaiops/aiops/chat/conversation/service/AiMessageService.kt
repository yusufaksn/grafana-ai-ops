package com.grafanaaiops.aiops.chat.conversation.service

import com.grafanaaiops.aiops.chat.conversation.enum.MessageRole
import com.grafanaaiops.aiops.chat.conversation.model.AiMessageEntity
import java.util.UUID

interface AiMessageService {

    fun record(
        userId: UUID,
        conversationId: UUID,
        modelId: UUID,
        role: MessageRole,
        content: String,
        mcpServerId: UUID? = null
    )

    fun getHistory(
        userId: UUID,
        conversationId: UUID,
        mcpServerId: UUID? = null
    ): List<AiMessageEntity>
}