package com.grafanaaiops.aiops.chat.service

import java.util.UUID

interface AiTokenUsageService {

    fun record(
        userId: UUID,
        modelId: UUID,
        inputTokens: Long,
        outputTokens: Long,
        totalTokens: Long
    )

    fun checkLimit(userId: UUID, modelId: UUID)

}