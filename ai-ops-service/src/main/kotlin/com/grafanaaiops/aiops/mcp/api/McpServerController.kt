package com.grafanaaiops.aiops.mcp.api

import com.grafanaaiops.aiops.common.dto.ApiResponse
import com.grafanaaiops.aiops.mcp.component.McpToolSynchronizer
import com.grafanaaiops.aiops.mcp.dto.McpServerRequest
import com.grafanaaiops.aiops.mcp.dto.McpServerResponse
import com.grafanaaiops.aiops.mcp.model.McpServerEntity
import com.grafanaaiops.aiops.mcp.service.McpServerService
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.*
import java.util.UUID

@RestController
@RequestMapping("/api/admin/mcp/servers")
@PreAuthorize("hasRole('ADMIN')")
class McpServerController(
    private val service: McpServerService,
    private val synchronizer: McpToolSynchronizer
) {
    @GetMapping
    fun list() = ApiResponse(data = service.list().map(::response), status = 200)

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun create(@Valid @RequestBody request: McpServerRequest) = save(null, request)

    @PutMapping("/{id}")
    fun update(@PathVariable id: UUID, @Valid @RequestBody request: McpServerRequest) = save(id, request)

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun delete(@PathVariable id: UUID) {
        synchronizer.refresh(service.delete(id))
    }

    private fun save(id: UUID?, request: McpServerRequest): ApiResponse<McpServerResponse> {
        val server = service.save(id, request)
        // Reconnect after the transaction commits, without holding a database connection.
        synchronizer.refresh(server.code)
        return ApiResponse(data = response(server), status = if (id == null) 201 else 200)
    }

    private fun response(server: McpServerEntity) =
        McpServerResponse.from(server, server.code in synchronizer.callbacks)
}
