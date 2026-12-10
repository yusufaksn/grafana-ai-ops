package com.grafanaaiops.aiops.common.dto

import java.time.LocalDateTime

data class ApiResponse<T>(
    val data: T?,
    val message: String? = null,
    val status: Int,
    val timestamp: LocalDateTime = LocalDateTime.now()
)