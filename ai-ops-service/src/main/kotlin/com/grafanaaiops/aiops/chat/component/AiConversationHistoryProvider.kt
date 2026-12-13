package com.grafanaaiops.aiops.chat.component

import com.grafanaaiops.aiops.chat.conversation.enum.MessageRole
import com.grafanaaiops.aiops.chat.conversation.service.AiMessageService
import org.springframework.ai.chat.messages.AssistantMessage
import org.springframework.ai.chat.messages.Message
import org.springframework.ai.chat.messages.UserMessage
import org.springframework.stereotype.Component
import java.util.UUID

@Component
class AiConversationHistoryProvider(
    private val aiMessageService: AiMessageService
) {

    fun getHistory(
        userId: UUID,
        conversationId: UUID
    ): List<Message> {
        return aiMessageService.getHistory(userId, conversationId)
            .map {
                when (it.role) {
                    MessageRole.USER -> UserMessage(it.content)
                    MessageRole.ASSISTANT -> AssistantMessage(it.content)
                }
            }
    }
}