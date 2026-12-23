package com.grafanaaiops.aiops.mcp.dto

import com.grafanaaiops.aiops.mcp.model.McpToolEntity
import java.time.Instant
import java.util.UUID

data class McpToolResponse(
    val id: UUID,
    val name: String,
    val serverName: String,
    val description: String?,
    val inputSchema: Map<String, Any?>,
    val annotations: Map<String, Any?>?,
    val enabled: Boolean,
    val available: Boolean,
    val lastSyncedAt: Instant,
    val createdAt: Instant,
    val createdBy: String,
    val updatedAt: Instant?,
    val updatedBy: String?
) {
    companion object {
        fun from(entity: McpToolEntity) = McpToolResponse(
            id = entity.id!!,
            name = entity.name,
            serverName = entity.serverName,
            description = entity.description,
            inputSchema = entity.inputSchema,
            annotations = entity.annotations,
            enabled = entity.enabled,
            available = entity.available,
            lastSyncedAt = entity.lastSyncedAt,
            createdAt = entity.createdAt,
            createdBy = entity.createdBy,
            updatedAt = entity.updatedAt,
            updatedBy = entity.updatedBy
        )
    }
}

data class UpdateMcpToolStatusRequest(
    val enabled: Boolean
)