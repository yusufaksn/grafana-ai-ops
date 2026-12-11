package com.grafanaaiops.aiops.chat.service

import com.grafanaaiops.aiops.chat.dto.AiUsageLimitResponse
import com.grafanaaiops.aiops.chat.dto.CreateAiUsageLimitRequest
import com.grafanaaiops.aiops.chat.dto.UpdateAiUsageLimitRequest
import java.util.UUID

interface AiUsageLimitService {

    fun save(
        request: CreateAiUsageLimitRequest
    ): AiUsageLimitResponse

    fun update(
        id: UUID,
        request: UpdateAiUsageLimitRequest
    ): AiUsageLimitResponse

    fun findById(id: UUID): AiUsageLimitResponse

    fun findAll(): List<AiUsageLimitResponse>

    fun findAllByUserId(userId: UUID): List<AiUsageLimitResponse>

    fun findAllByModelId(modelId: UUID): List<AiUsageLimitResponse>

    fun deleteById(id: UUID)
}