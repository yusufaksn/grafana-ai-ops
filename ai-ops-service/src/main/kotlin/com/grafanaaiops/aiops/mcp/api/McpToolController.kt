package com.grafanaaiops.aiops.mcp.api

import com.grafanaaiops.aiops.common.dto.ApiResponse
import com.grafanaaiops.aiops.mcp.component.McpToolSynchronizer
import com.grafanaaiops.aiops.mcp.dto.McpToolResponse
import com.grafanaaiops.aiops.mcp.dto.UpdateMcpToolStatusRequest
import com.grafanaaiops.aiops.mcp.service.McpToolService
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.*
import java.util.UUID

@RestController
@RequestMapping("/api/admin/mcp/tools")
@PreAuthorize("hasRole('ADMIN')")
class McpToolController(
    private val mcpToolService: McpToolService,
    private val mcpToolSynchronizer: McpToolSynchronizer
) {

    @GetMapping
    fun findAll(): ResponseEntity<ApiResponse<List<McpToolResponse>>> {
        return ResponseEntity.ok(
            ApiResponse(
                data = mcpToolService.findAll(),
                message = "MCP tools retrieved successfully",
                status = HttpStatus.OK.value()
            )
        )
    }

    @GetMapping("/{id}")
    fun findById(
        @PathVariable id: UUID
    ): ResponseEntity<ApiResponse<McpToolResponse>> {
        return ResponseEntity.ok(
            ApiResponse(
                data = mcpToolService.findById(id),
                message = "MCP tool retrieved successfully",
                status = HttpStatus.OK.value()
            )
        )
    }

    @PatchMapping("/{id}/status")
    fun updateStatus(
        @PathVariable id: UUID,
        @RequestBody @Valid request: UpdateMcpToolStatusRequest
    ): ResponseEntity<ApiResponse<McpToolResponse>> {
        return ResponseEntity.ok(
            ApiResponse(
                data = mcpToolService.updateStatus(id, request),
                message = "MCP tool status updated successfully",
                status = HttpStatus.OK.value()
            )
        )
    }

    @PostMapping("/sync")
    fun sync(): ResponseEntity<ApiResponse<List<String>>> {
        val failures = mcpToolSynchronizer.sync()

        return ResponseEntity.ok(
            ApiResponse(
                data = failures,
                message = if (failures.isEmpty()) "MCP tools synchronized successfully" else "Some MCP servers failed",
                status = HttpStatus.OK.value()
            )
        )
    }
}