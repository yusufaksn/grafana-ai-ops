package com.grafanaaiops.aiops.chat.dto

interface AiUsageLimitProjection {
    val limitDefined: Boolean
    val dailyExceeded: Boolean
    val monthlyExceeded: Boolean
}