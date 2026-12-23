package com.grafanaaiops.aiops.chat.conversation.repository

import com.grafanaaiops.aiops.chat.conversation.model.AiMessageEntity
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface AiMessageRepository : JpaRepository<AiMessageEntity, UUID> {

    fun findTop10ByConversationIdAndMcpServerIdOrderByCreatedAtDescIdDesc(
        conversationId: UUID,
        mcpServerId: UUID?
    ): List<AiMessageEntity>

    fun findByConversationIdOrderByCreatedAtAscIdAsc(
        conversationId: UUID
    ): List<AiMessageEntity>
}