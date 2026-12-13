package com.grafanaaiops.aiops.mcp.service

import com.grafanaaiops.aiops.mcp.dto.McpToolResponse
import com.grafanaaiops.aiops.mcp.dto.UpdateMcpToolStatusRequest
import java.util.UUID

interface McpToolService {

    fun findAll(): List<McpToolResponse>

    fun findById(id: UUID): McpToolResponse

    fun updateStatus(
        id: UUID,
        request: UpdateMcpToolStatusRequest
    ): McpToolResponse
}