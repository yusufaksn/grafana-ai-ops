package com.grafanaaiops.aiops.chat.service

import com.grafanaaiops.aiops.chat.dto.AiSystemPromptResponse
import com.grafanaaiops.aiops.chat.dto.CreateAiSystemPromptRequest
import com.grafanaaiops.aiops.chat.dto.UpdateAiSystemPromptRequest
import java.util.UUID

interface AiSystemPromptService {

    fun findAll(): List<AiSystemPromptResponse>

    fun findById(id: UUID): AiSystemPromptResponse

    fun findDefault(): AiSystemPromptResponse

    fun create(
        request: CreateAiSystemPromptRequest
    ): AiSystemPromptResponse

    fun update(
        id: UUID,
        request: UpdateAiSystemPromptRequest
    ): AiSystemPromptResponse

    fun delete(id: UUID)
}