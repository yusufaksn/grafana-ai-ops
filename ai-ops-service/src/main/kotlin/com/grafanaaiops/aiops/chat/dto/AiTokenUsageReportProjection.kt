package com.grafanaaiops.aiops.chat.dto

import java.time.LocalDate
import java.util.UUID

interface AiTokenUsageReportProjection {

    val usageDate: LocalDate
    val userId: UUID
    val username: String
    val providerName: String
    val modelName: String
    val inputTokens: Long
    val outputTokens: Long
    val totalTokens: Long
}