package com.grafanaaiops.aiops.mcp.service

import com.grafanaaiops.aiops.chat.config.McpConfiguration
import com.grafanaaiops.aiops.common.component.SoftDeleteComponent
import com.grafanaaiops.aiops.mcp.dto.McpServerRequest
import com.grafanaaiops.aiops.mcp.model.McpServerEntity
import com.grafanaaiops.aiops.mcp.repository.McpServerRepository
import com.grafanaaiops.aiops.mcp.repository.McpToolRepository
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.HttpStatus
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import java.util.UUID

@Service
@PreAuthorize("hasRole('ADMIN')")
@Transactional(readOnly = true)
class McpServerService(
    private val servers: McpServerRepository,
    private val tools: McpToolRepository,
    private val configuration: McpConfiguration,
    private val softDelete: SoftDeleteComponent
) {
    fun list() = servers.findAllByDeletedAtIsNullOrderByNameAsc()

    @Transactional
    fun save(id: UUID?, request: McpServerRequest): McpServerEntity {
        val server = id?.let { get(it) } ?: McpServerEntity(request.name, request.code)
        if (request.code != server.code) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Server code cannot be changed")
        }
        val keyRef = request.apiKeyRef?.takeIf { it.isNotBlank() }
        val resetPermissions = id == null || server.endpoint != request.endpoint || server.apiKeyRef != keyRef
        server.name = request.name.trim()
        server.enabled = request.enabled
        server.baseUrlRef = request.baseUrlRef
        server.apiKeyRef = keyRef
        server.endpoint = request.endpoint
        configuration.validate(server)
        try {
            servers.saveAndFlush(server)
        } catch (exception: DataIntegrityViolationException) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "MCP server code already exists", exception)
        }
        if (!server.enabled || resetPermissions) {
            tools.findAllByServerName(server.code).forEach {
                it.available = false
                if (resetPermissions) it.enabled = false
            }
        }
        return server
    }

    @Transactional
    fun delete(id: UUID): String {
        val server = get(id)
        server.enabled = false
        softDelete.delete(server)
        tools.findAllByServerName(server.code).forEach {
            it.enabled = false
            it.available = false
        }
        return server.code
    }

    private fun get(id: UUID) = servers.findByIdAndDeletedAtIsNull(id)
        ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "MCP server not found")
}
