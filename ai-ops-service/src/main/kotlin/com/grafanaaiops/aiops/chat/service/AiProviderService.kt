package com.grafanaaiops.aiops.chat.service

import com.grafanaaiops.aiops.chat.dto.AiProviderResponse
import com.grafanaaiops.aiops.chat.dto.CreateAiProviderRequest
import com.grafanaaiops.aiops.chat.dto.UpdateAiProviderRequest
import java.util.UUID

interface AiProviderService {

    fun findAll(): List<AiProviderResponse>

    fun findById(id: UUID): AiProviderResponse

    fun create(
        request: CreateAiProviderRequest
    ): AiProviderResponse

    fun update(
        id: UUID,
        request: UpdateAiProviderRequest
    ): AiProviderResponse

    fun delete(id: UUID)
}