package com.grafanaaiops.aiops.mcp.component

import com.grafanaaiops.aiops.mcp.model.McpToolEntity
import com.grafanaaiops.aiops.mcp.repository.McpToolRepository
import io.modelcontextprotocol.spec.McpSchema
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import tools.jackson.core.type.TypeReference
import tools.jackson.databind.json.JsonMapper
import java.time.Instant

@Component
class McpToolRegistry(
    private val repository: McpToolRepository,
    private val jsonMapper: JsonMapper
) {

    @Transactional
    fun register(server: String, tools: List<McpSchema.Tool>) {
        val now = Instant.now()

        val existingTools = repository.findAllByServerName(server)
            .associateBy { it.name }

        val discoveredNames = tools
            .map { it.name() }
            .toSet()

        require(discoveredNames.size == tools.size) {
            "Duplicate MCP tool names discovered"
        }

        tools.forEach { tool ->
            val existing = existingTools[tool.name()]

            val inputSchema = toMap(tool.inputSchema())
            val annotations = tool.annotations()?.let { toMap(it) }

            if (existing == null) {
                repository.save(
                    McpToolEntity(
                        serverName = server,
                        name = tool.name(),
                        description = tool.description(),
                        inputSchema = inputSchema,
                        annotations = annotations,
                        enabled = false,
                        available = true,
                        lastSyncedAt = now,
                        createdAt = now,
                        createdBy = "SYSTEM"
                    )
                )
            } else {
                val changed =
                    existing.description != tool.description() ||
                            existing.inputSchema != inputSchema ||
                            existing.annotations != annotations ||
                            !existing.available

                if (changed) {
                    existing.description = tool.description()
                    existing.inputSchema = inputSchema
                    existing.annotations = annotations
                    existing.available = true
                    existing.updatedAt = now
                    existing.updatedBy = "SYSTEM"
                }

                existing.lastSyncedAt = now
            }
        }

        existingTools.values
            .filter { it.available && it.name !in discoveredNames }
            .forEach {
                it.available = false
                it.updatedAt = now
                it.updatedBy = "SYSTEM"
            }
    }

    @Transactional
    fun disableMissingServers(servers: Set<String>) {
        repository.findAllByAvailableTrue().filter { it.serverName !in servers }.forEach {
            it.available = false
            it.updatedAt = Instant.now()
            it.updatedBy = "SYSTEM"
        }
    }

    private fun toMap(value: Any): Map<String, Any?> {
        return jsonMapper.convertValue(
            value,
            object : TypeReference<Map<String, Any?>>() {}
        )
    }
}