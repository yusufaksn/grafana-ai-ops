package com.grafanaaiops.aiops.chat.conversation.service.impl

import com.grafanaaiops.aiops.chat.conversation.dto.AiConversationResponse
import com.grafanaaiops.aiops.chat.conversation.dto.CreateAiConversationRequest
import com.grafanaaiops.aiops.chat.conversation.dto.UpdateAiConversationRequest
import com.grafanaaiops.aiops.chat.conversation.dto.AiMessageResponse
import com.grafanaaiops.aiops.chat.conversation.repository.AiMessageRepository
import com.grafanaaiops.aiops.chat.service.McpChatToolService
import com.grafanaaiops.aiops.chat.conversation.model.AiConversationEntity
import com.grafanaaiops.aiops.chat.conversation.repository.AiConversationRepository
import com.grafanaaiops.aiops.chat.conversation.service.AiConversationService
import com.grafanaaiops.aiops.common.component.CurrentUserIdProvider
import com.grafanaaiops.aiops.common.component.SoftDeleteComponent
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import java.util.UUID

@Service
class AiConversationServiceImpl(
    private val aiConversationRepository: AiConversationRepository,
    private val currentUserIdProvider: CurrentUserIdProvider,
    private val messages: AiMessageRepository,
    private val mcpTools: McpChatToolService,
    private val softDeleteComponent: SoftDeleteComponent
) : AiConversationService {

    @Transactional(readOnly = true)
    override fun findAll(): List<AiConversationResponse> {
        return aiConversationRepository
            .findAllByUserId(currentUserIdProvider.getCurrentUserId())
            .map { toResponse(it) }
    }

    @Transactional(readOnly = true)
    override fun findById(id: UUID): AiConversationResponse {
        return toResponse(findEntityById(id))
    }

    @Transactional(readOnly = true)
    override fun messages(id: UUID): List<AiMessageResponse> {
        findEntityById(id)
        return messages.findByConversationIdOrderByCreatedAtAscIdAsc(id)
            .map { AiMessageResponse(it.role, it.content, it.mcpServerId) }
    }

    @Transactional
    override fun create(
        request: CreateAiConversationRequest
    ): AiConversationResponse {
        request.mcpServerId?.let { mcpTools.select(it) }
        val entity = AiConversationEntity(
            mcpServerId = request.mcpServerId,
            userId = currentUserIdProvider.getCurrentUserId(),
            title = request.message.trim().take(60)
        )

        return toResponse(aiConversationRepository.saveAndFlush(entity))
    }

    @Transactional
    override fun update(
        id: UUID,
        request: UpdateAiConversationRequest
    ): AiConversationResponse {
        val entity = findEntityById(id)

        entity.title = request.title.trim()

        return toResponse(aiConversationRepository.saveAndFlush(entity))
    }

    @Transactional
    override fun delete(id: UUID) {
        val entity = findEntityById(id)

        softDeleteComponent.delete(entity)

        aiConversationRepository.saveAndFlush(entity)
    }

    private fun findEntityById(id: UUID): AiConversationEntity {
        return aiConversationRepository.findByIdAndUserIdAndDeletedAtIsNull(
            id,
            currentUserIdProvider.getCurrentUserId()
        ) ?: throw ResponseStatusException(
            HttpStatus.NOT_FOUND,
            "Conversation not found"
        )
    }

    private fun toResponse(
        entity: AiConversationEntity
    ): AiConversationResponse {
        return AiConversationResponse(
            id = requireNotNull(entity.id),
            userId = entity.userId,
            title = entity.title,
            createdAt = entity.createdAt,
            updatedAt = entity.updatedAt,
            mcpServerId = entity.mcpServerId
        )
    }
}