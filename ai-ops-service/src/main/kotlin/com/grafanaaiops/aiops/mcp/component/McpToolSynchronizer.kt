package com.grafanaaiops.aiops.mcp.component

import io.modelcontextprotocol.client.McpSyncClient
import io.modelcontextprotocol.spec.McpSchema
import org.slf4j.LoggerFactory
import org.springframework.boot.context.event.ApplicationReadyEvent
import org.springframework.context.event.EventListener
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component

@Component
class McpToolSynchronizer(
    private val mcpSyncClients: List<McpSyncClient>,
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

    @Synchronized
    fun sync() {
        val client = mcpSyncClients.single()
        val tools = mutableListOf<McpSchema.Tool>()

        var cursor: String? = null

        do {
            val result = if (cursor == null) {
                client.listTools()
            } else {
                client.listTools(cursor)
            }

            tools.addAll(result.tools())
            cursor = result.nextCursor()

        } while (cursor != null)

        mcpToolRegistry.register(tools)

        logger.info(
            "MCP tool synchronization completed: {} tools",
            tools.size
        )
    }
}