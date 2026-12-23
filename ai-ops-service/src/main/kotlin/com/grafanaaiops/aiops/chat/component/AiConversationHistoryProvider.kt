package com.grafanaaiops.aiops.chat.component

import com.grafanaaiops.aiops.chat.conversation.enum.MessageRole
import com.grafanaaiops.aiops.chat.conversation.service.AiMessageService
import org.springframework.ai.chat.messages.AssistantMessage
import org.springframework.ai.chat.messages.Message
import org.springframework.ai.chat.messages.UserMessage
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import java.util.UUID

@Component
class AiConversationHistoryProvider(
    private val aiMessageService: AiMessageService,
    @Value("\${app.chat.history-max-chars:12000}") private val maxChars: Int
) {

    fun getHistory(
        userId: UUID,
        conversationId: UUID,
        mcpServerId: UUID? = null
    ): List<Message> {
        var remaining = maxChars
        return aiMessageService.getHistory(userId, conversationId, mcpServerId)
            .takeLastWhile {
                remaining -= it.content.length
                remaining >= 0
            }
            .dropWhile { it.role != MessageRole.USER }
            .map {
                when (it.role) {
                    MessageRole.USER -> UserMessage(it.content)
                    MessageRole.ASSISTANT -> AssistantMessage(it.content)
                }
            }
    }
}