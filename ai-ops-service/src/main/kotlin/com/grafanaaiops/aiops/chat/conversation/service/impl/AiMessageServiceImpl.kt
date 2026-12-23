package com.grafanaaiops.aiops.chat.conversation.service.impl

import com.grafanaaiops.aiops.chat.conversation.enum.MessageRole
import com.grafanaaiops.aiops.chat.conversation.model.AiConversationEntity
import com.grafanaaiops.aiops.chat.conversation.model.AiMessageEntity
import com.grafanaaiops.aiops.chat.conversation.repository.AiConversationRepository
import com.grafanaaiops.aiops.chat.conversation.repository.AiMessageRepository
import com.grafanaaiops.aiops.chat.conversation.service.AiMessageService
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import java.time.Instant
import java.util.UUID

@Service
class AiMessageServiceImpl(
    private val aiMessageRepository: AiMessageRepository,
    private val aiConversationRepository: AiConversationRepository
) : AiMessageService {

    @Transactional
    override fun record(
        userId: UUID,
        conversationId: UUID,
        modelId: UUID,
        role: MessageRole,
        content: String,
        mcpServerId: UUID?
    ) {
        val conversation = findConversation(userId, conversationId)

        aiMessageRepository.save(
            AiMessageEntity(
                conversationId = conversationId,
                modelId = modelId,
                role = role,
                content = content,
                mcpServerId = mcpServerId
            )
        )

        if (role == MessageRole.USER) conversation.mcpServerId = mcpServerId
        conversation.updatedAt = Instant.now()
        conversation.updatedBy = userId
    }

    @Transactional(readOnly = true)
    override fun getHistory(
        userId: UUID,
        conversationId: UUID,
        mcpServerId: UUID?
    ): List<AiMessageEntity> {
        findConversation(userId, conversationId)

        return aiMessageRepository
            .findTop10ByConversationIdAndMcpServerIdOrderByCreatedAtDescIdDesc(conversationId, mcpServerId)
            .reversed()
    }

    private fun findConversation(
        userId: UUID,
        conversationId: UUID
    ): AiConversationEntity {
        return aiConversationRepository
            .findByIdAndUserIdAndDeletedAtIsNull(conversationId, userId)
            ?: throw ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Conversation not found"
            )
    }
}