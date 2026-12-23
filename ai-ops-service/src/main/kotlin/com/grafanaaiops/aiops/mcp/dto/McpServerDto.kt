package com.grafanaaiops.aiops.mcp.dto

import com.grafanaaiops.aiops.mcp.model.McpServerEntity
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size
import java.util.UUID

data class McpServerRequest(
    @field:NotBlank @field:Size(max = 100)
    val name: String,
    @field:Pattern(regexp = "[a-z][a-z0-9-]{0,49}")
    val code: String,
    @field:NotBlank @field:Size(max = 128)
    val baseUrlRef: String,
    @field:Size(max = 128)
    val apiKeyRef: String? = null,
    @field:Pattern(regexp = "/[a-zA-Z0-9_-]+(/[a-zA-Z0-9_-]+)*/?|/")
    @field:Size(max = 255)
    val endpoint: String = "/mcp",
    val enabled: Boolean = false
)

data class McpServerResponse(
    val id: UUID,
    val name: String,
    val code: String,
    val baseUrlRef: String,
    val apiKeyRef: String?,
    val endpoint: String,
    val enabled: Boolean,
    val connected: Boolean
) {
    companion object {
        fun from(server: McpServerEntity, connected: Boolean) = McpServerResponse(
            server.id!!, server.name, server.code, server.baseUrlRef, server.apiKeyRef,
            server.endpoint, server.enabled, server.enabled && connected
        )
    }
}
