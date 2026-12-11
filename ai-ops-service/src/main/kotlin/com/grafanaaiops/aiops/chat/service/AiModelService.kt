package com.grafanaaiops.aiops.chat.service

import com.grafanaaiops.aiops.chat.dto.AiModelResponse
import com.grafanaaiops.aiops.chat.dto.CreateAiModelRequest
import com.grafanaaiops.aiops.chat.dto.UpdateAiModelRequest
import java.util.UUID

interface AiModelService {

    fun findAll(): List<AiModelResponse>

    fun findById(id: UUID): AiModelResponse

    fun create(request: CreateAiModelRequest): AiModelResponse

    fun update(id: UUID, request: UpdateAiModelRequest): AiModelResponse

    fun delete(id: UUID)
}