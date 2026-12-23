package com.grafanaaiops.aiops.chat.conversation.service

import com.grafanaaiops.aiops.chat.conversation.dto.AiConversationResponse
import com.grafanaaiops.aiops.chat.conversation.dto.CreateAiConversationRequest
import com.grafanaaiops.aiops.chat.conversation.dto.UpdateAiConversationRequest
import com.grafanaaiops.aiops.chat.conversation.dto.AiMessageResponse
import java.util.UUID

interface AiConversationService {

    fun findAll(): List<AiConversationResponse>

    fun messages(id: UUID): List<AiMessageResponse>

    fun findById(id: UUID): AiConversationResponse

    fun create(request: CreateAiConversationRequest): AiConversationResponse

    fun update(
        id: UUID,
        request: UpdateAiConversationRequest
    ): AiConversationResponse

    fun delete(id: UUID)
}