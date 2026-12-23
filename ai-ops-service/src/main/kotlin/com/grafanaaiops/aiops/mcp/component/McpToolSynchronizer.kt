package com.grafanaaiops.aiops.mcp.component

import com.grafanaaiops.aiops.chat.config.McpConfiguration
import com.grafanaaiops.aiops.mcp.model.McpServerEntity
import com.grafanaaiops.aiops.mcp.repository.McpServerRepository
import io.modelcontextprotocol.client.McpSyncClient
import io.modelcontextprotocol.spec.McpSchema
import jakarta.annotation.PreDestroy
import org.slf4j.LoggerFactory
import org.springframework.ai.mcp.SyncMcpToolCallback
import org.springframework.boot.context.event.ApplicationReadyEvent
import org.springframework.context.event.EventListener
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import java.util.UUID

@Component
class McpToolSynchronizer(
    private val servers: McpServerRepository,
    private val factory: McpConfiguration,
    private val mcpToolRegistry: McpToolRegistry
) {

    private val logger = LoggerFactory.getLogger(javaClass)

    @Scheduled(
        cron = "\${app.mcp.sync-cron:0 0 3 * * MON}",
        zone = "Europe/Istanbul"
    )
    @EventListener(ApplicationReadyEvent::class)
    fun onApplicationReady() {
        try {
            sync()
        } catch (exception: Exception) {
            logger.error("MCP tool synchronization failed", exception)
        }
    }

    @Volatile
    final var callbacks: Map<String, List<SyncMcpToolCallback>> = emptyMap()
        private set

    private val clients = mutableMapOf<String, McpSyncClient>()

    @Synchronized
    fun sync(): List<String> {
        val active = servers.findAllByEnabledTrueAndDeletedAtIsNull()
        val codes = active.map { it.code }.toSet()
        (clients.keys - codes).forEach { disconnect(it) }
        val failures = active.filterNot { connect(it) }.map { it.code }
        mcpToolRegistry.disableMissingServers(callbacks.keys)
        return failures
    }

    @Synchronized
    fun refresh(code: String) {
        val server = servers.findByCodeAndDeletedAtIsNull(code)
        if (server?.enabled == true && connect(server)) return
        disconnect(code)
        mcpToolRegistry.register(code, emptyList())
    }

    private fun connect(server: McpServerEntity): Boolean {
        val code = server.code
        var pending: McpSyncClient? = null
        try {
            val client = factory.create(server)
            pending = client
            client.initialize()
            val tools = listTools(client)
            val bindings = tools.map { tool ->
                SyncMcpToolCallback.builder()
                    .mcpClient(client)
                    .tool(tool)
                    .prefixedToolName(callbackName(code, tool.name()))
                    .build()
            }
            mcpToolRegistry.register(code, tools)
            val previous = clients.put(code, client)
            callbacks = callbacks + (code to bindings)
            previous?.let { close(it) }
            logger.info("Synchronized {} tools from {}", tools.size, code)
            return true
        } catch (exception: Exception) {
            pending?.let { close(it) }
            disconnect(code)
            logger.warn("MCP synchronization failed for {} ({})", code, exception.javaClass.simpleName)
            return false
        }
    }

    private fun disconnect(code: String) {
        callbacks = callbacks - code
        clients.remove(code)?.let { close(it) }
    }

    private fun close(client: McpSyncClient) {
        runCatching { client.close() }.onFailure { logger.warn("Unable to close MCP client") }
    }

    @PreDestroy
    @Synchronized
    fun shutdown() {
        clients.keys.toList().forEach { disconnect(it) }
    }

    private fun callbackName(server: String, name: String): String {
        val raw = "${server}__${name}"
        val safe = raw.replace(Regex("[^A-Za-z0-9_-]"), "_")
        if (raw == safe && safe.length <= 64 && "__" !in server && !server.endsWith("_")) return safe
        val suffix = UUID.nameUUIDFromBytes("${server.length}:$raw".toByteArray()).toString().take(12)
        return safe.take(51) + "_" + suffix
    }

    private fun listTools(client: McpSyncClient): List<McpSchema.Tool> {
        val tools = mutableListOf<McpSchema.Tool>()
        val cursors = mutableSetOf<String>()
        var cursor: String? = null
        do {
            val result = if (cursor == null) client.listTools() else client.listTools(cursor)
            tools.addAll(result.tools())
            cursor = result.nextCursor()
            check(cursor == null || cursors.add(cursor)) { "Repeated MCP pagination cursor" }
        } while (cursor != null)
        return tools
    }
}
