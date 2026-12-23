package com.grafanaaiops.aiops.chat

import com.grafanaaiops.aiops.chat.component.AiConversationHistoryProvider
import com.grafanaaiops.aiops.chat.conversation.enum.MessageRole
import com.grafanaaiops.aiops.chat.conversation.model.AiMessageEntity
import com.grafanaaiops.aiops.chat.conversation.service.AiMessageService
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.mockito.Mockito.*
import java.util.UUID

class AiConversationHistoryProviderTest {
    @Test
    fun `history keeps the newest complete turns within budget`() {
        val service = mock(AiMessageService::class.java)
        val user = UUID.randomUUID()
        val id = UUID.randomUUID()
        fun message(role: MessageRole, text: String) =
            AiMessageEntity(conversationId = id, modelId = UUID.randomUUID(), role = role, content = text)
        `when`(service.getHistory(user, id)).thenReturn(listOf(
            message(MessageRole.USER, "old"), message(MessageRole.ASSISTANT, "yes"),
            message(MessageRole.USER, "new"), message(MessageRole.ASSISTANT, "ok")
        ))
        fun history(limit: Int) = AiConversationHistoryProvider(service, limit).getHistory(user, id).map { it.text }
        assertEquals(listOf("new", "ok"), history(8))
        assertEquals(listOf("new", "ok"), history(5))
        assertTrue(history(4).isEmpty())
        assertTrue(history(0).isEmpty())
    }
}
