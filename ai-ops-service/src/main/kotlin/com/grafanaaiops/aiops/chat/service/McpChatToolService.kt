package com.grafanaaiops.aiops.chat.service

import com.grafanaaiops.aiops.mcp.component.McpToolSelector
import com.grafanaaiops.aiops.mcp.component.McpToolSynchronizer
import com.grafanaaiops.aiops.mcp.repository.McpServerRepository
import org.springframework.ai.chat.model.ToolContext
import org.springframework.ai.tool.ToolCallback
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.web.server.ResponseStatusException
import java.util.UUID

data class ChatMcpServer(val id: UUID, val name: String, val available: Boolean)

@Service
class McpChatToolService(
    private val synchronizer: McpToolSynchronizer,
    private val selector: McpToolSelector,
    private val servers: McpServerRepository,
    @Value("\${app.mcp.result-max-chars:16000}") private val maxResultChars: Int = 16000
) {
    fun options(): List<ChatMcpServer> {
        val enabled = selector.getEnabledToolNames()
        val callbacks = synchronizer.callbacks
        return servers.findAllByEnabledTrueAndDeletedAtIsNull().sortedBy { it.name }.map { server ->
            val available = callbacks[server.code].orEmpty().any {
                it.originalToolName in enabled[server.code].orEmpty()
            }
            ChatMcpServer(server.id!!, server.name, available)
        }
    }

    fun select(serverId: UUID?): Array<ToolCallback> {
        if (serverId == null) return emptyArray()
        val server = servers.findByIdAndDeletedAtIsNull(serverId)?.takeIf { it.enabled }
            ?: unavailable()
        val enabled = selector.getEnabledToolNames()[server.code].orEmpty()
        val tools = synchronizer.callbacks[server.code].orEmpty().filter { it.originalToolName in enabled }
        if (tools.isEmpty()) unavailable()
        check(tools.map { it.toolDefinition.name() }.distinct().size == tools.size) {
            "Conflicting MCP callback names"
        }
        return tools.map { BoundedToolCallback(it, maxResultChars) }.toTypedArray()
    }

    private fun unavailable(): Nothing = throw ResponseStatusException(
        HttpStatus.CONFLICT, "The selected MCP server is unavailable. Choose another server."
    )
}

internal class BoundedToolCallback(
    private val delegate: ToolCallback,
    private val maxChars: Int
) : ToolCallback by delegate {
    override fun call(toolInput: String): String = limit(delegate.call(toolInput))

    override fun call(toolInput: String, toolContext: ToolContext?): String =
        limit(delegate.call(toolInput, toolContext))

    private fun limit(result: String): String {
        if (maxChars <= 0 || result.length <= maxChars) return result
        val end = if (result[maxChars - 1].isHighSurrogate()) maxChars - 1 else maxChars
        return result.take(end) + "\n[MCP result truncated. Narrow the query for more detail.]"
    }
}
