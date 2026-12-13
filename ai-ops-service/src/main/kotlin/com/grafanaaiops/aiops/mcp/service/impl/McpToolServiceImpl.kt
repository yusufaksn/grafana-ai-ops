package com.grafanaaiops.aiops.mcp.service.impl

import com.grafanaaiops.aiops.common.component.CurrentUserIdProvider
import com.grafanaaiops.aiops.mcp.dto.McpToolResponse
import com.grafanaaiops.aiops.mcp.dto.UpdateMcpToolStatusRequest
import com.grafanaaiops.aiops.mcp.model.McpToolEntity
import com.grafanaaiops.aiops.mcp.repository.McpToolRepository
import com.grafanaaiops.aiops.mcp.service.McpToolService
import org.springframework.http.HttpStatus
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import java.time.Instant
import java.util.UUID

@Service
@PreAuthorize("hasRole('ADMIN')")
@Transactional(readOnly = true)
class McpToolServiceImpl(
    private val repository: McpToolRepository,
    private val currentUserIdProvider: CurrentUserIdProvider
) : McpToolService {

    override fun findAll(): List<McpToolResponse> =
        repository.findAllByOrderByNameAsc()
            .map(McpToolResponse::from)

    override fun findById(id: UUID): McpToolResponse =
        McpToolResponse.from(getEntity(id))

    @Transactional
    override fun updateStatus(
        id: UUID,
        request: UpdateMcpToolStatusRequest
    ): McpToolResponse {

        val entity = getEntity(id)

        if (request.enabled && !entity.available) {
            throw ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Unavailable MCP tool cannot be enabled"
            )
        }

        if (entity.enabled == request.enabled) {
            return McpToolResponse.from(entity)
        }

        entity.enabled = request.enabled
        entity.updatedAt = Instant.now()
        entity.updatedBy = currentUserIdProvider
            .getCurrentUserId()
            .toString()

        return McpToolResponse.from(
            repository.saveAndFlush(entity)
        )
    }

    private fun getEntity(id: UUID): McpToolEntity =
        repository.findById(id).orElseThrow {
            ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "MCP tool not found"
            )
        }
}