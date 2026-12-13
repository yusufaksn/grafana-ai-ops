package com.grafanaaiops.aiops.chat.service

import java.util.UUID
import com.grafanaaiops.aiops.chat.dto.AiTokenUsageReportProjection
import java.time.Instant

interface AiTokenUsageService {

    fun record(
        userId: UUID,
        modelId: UUID,
        inputTokens: Long,
        outputTokens: Long,
        totalTokens: Long
    )

    fun checkLimit(userId: UUID, modelId: UUID)

    fun findUsageReport(
        startDate: Instant,
        endDate: Instant
    ): List<AiTokenUsageReportProjection>
}