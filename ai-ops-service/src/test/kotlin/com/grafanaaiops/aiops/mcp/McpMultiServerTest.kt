package com.grafanaaiops.aiops.mcp

import com.grafanaaiops.aiops.chat.service.McpChatToolService
import com.grafanaaiops.aiops.chat.service.BoundedToolCallback
import com.grafanaaiops.aiops.chat.config.McpConfiguration
import com.grafanaaiops.aiops.mcp.model.McpServerEntity
import com.grafanaaiops.aiops.mcp.repository.McpServerRepository
import org.springframework.mock.env.MockEnvironment
import org.springframework.web.server.ResponseStatusException
import org.springframework.ai.tool.ToolCallback
import com.grafanaaiops.aiops.mcp.component.McpToolRegistry
import com.grafanaaiops.aiops.mcp.component.McpToolSelector
import com.grafanaaiops.aiops.mcp.component.McpToolSynchronizer
import io.modelcontextprotocol.client.McpSyncClient
import io.modelcontextprotocol.spec.McpSchema
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.mockito.Mockito.*
import java.util.UUID

class McpMultiServerTest {
    private val servers = mock(McpServerRepository::class.java)
    private val factory = mock(McpConfiguration::class.java)
    private val tool = McpSchema.Tool.builder("search", mapOf<String, Any>("type" to "object"))
        .description("Search").build()
    private val registry = mock(McpToolRegistry::class.java)
    private val sync = McpToolSynchronizer(servers, factory, registry)
    private val selector = mock(McpToolSelector::class.java)

    @Test
    fun `large MCP results are marked and short results pass through`() {
        val delegate = mock(ToolCallback::class.java)
        `when`(delegate.call("{}")).thenReturn("short")
        `when`(delegate.call("{}", null)).thenReturn("longer than five")
        val bounded = BoundedToolCallback(delegate, 5)
        assertEquals("short", bounded.call("{}"))
        assertTrue(bounded.call("{}", null).startsWith("longe\n[MCP result truncated"))
    }

    private fun client(server: String): McpSyncClient {
        val client = mock(McpSyncClient::class.java)

        `when`(client.listTools()).thenReturn(McpSchema.ListToolsResult(listOf(tool), null))
        `when`(client.callTool(any(McpSchema.CallToolRequest::class.java))).thenReturn(
            McpSchema.CallToolResult.builder().addTextContent("from $server").build()
        )
        return client
    }

    @Test
    fun `same tool on two servers has separate permissions and names`() {
        active("grafana", "logs")
        val service = McpChatToolService(sync, selector, servers)
        val (grafana, logs) = servers.findAllByEnabledTrueAndDeletedAtIsNull()
        assertTrue(sync.sync().isEmpty())
        `when`(selector.getEnabledToolNames()).thenReturn(mapOf("logs" to setOf("search")))
        assertTrue(service.select(null).isEmpty())
        assertThrows(ResponseStatusException::class.java) { service.select(grafana.id) }
        assertThrows(ResponseStatusException::class.java) { service.select(UUID.randomUUID()) }
        assertEquals("logs__search", service.select(logs.id).single().toolDefinition.name())
        `when`(selector.getEnabledToolNames()).thenReturn(
            mapOf("logs" to setOf("search"), "grafana" to setOf("search"))
        )
        assertTrue(service.select(logs.id).single().call("{}").contains("from logs"))
        assertTrue(service.select(grafana.id).single().call("{}").contains("from grafana"))
    }

    private fun active(vararg codes: String): List<McpSyncClient> {
        val entries = codes.map { McpServerEntity(it, it, enabled = true) }
        `when`(servers.findAllByEnabledTrueAndDeletedAtIsNull()).thenReturn(entries)
        return entries.map { entry ->
            entry.id = UUID.randomUUID()
            `when`(servers.findByIdAndDeletedAtIsNull(entry.id!!)).thenReturn(entry)
            val client = client(entry.code)
            `when`(factory.create(entry)).thenReturn(client)
            client
        }
    }

    @Test
    fun `disabled server is disconnected and excluded globally`() {
        val client = active("logs").single()
        sync.sync()
        `when`(servers.findByCodeAndDeletedAtIsNull("logs")).thenReturn(McpServerEntity("Logs", "logs"))
        sync.refresh("logs")
        verify(client).close()
        verify(registry).register("logs", emptyList())
        assertTrue(sync.callbacks.isEmpty())
    }

    @Test
    fun `only matching configuration references are accepted`() {
        val config = McpConfiguration(MockEnvironment()
            .withProperty("app.mcp.servers.logs.base-url", "http://localhost:9090"))
        val server = McpServerEntity("Logs", "logs", enabled = true)
        config.validate(server)
        server.apiKeyRef = "app.mcp.servers.grafana.api-key"
        assertThrows(ResponseStatusException::class.java) { config.validate(server) }
        server.apiKeyRef = "app.mcp.servers.logs.api-key"
        assertThrows(ResponseStatusException::class.java) { config.validate(server) }
        server.baseUrlRef = "spring.datasource.url"
        assertThrows(ResponseStatusException::class.java) { config.validate(server) }
    }

    @Test
    fun `failed server loses stale callbacks while other server finishes pagination`() {
        val (bad, good) = active("bad", "good")
        sync.sync()
        `when`(bad.listTools()).thenThrow(IllegalStateException("offline"))
        `when`(good.listTools()).thenReturn(McpSchema.ListToolsResult(emptyList(), "next"))
        `when`(good.listTools("next")).thenReturn(McpSchema.ListToolsResult(listOf(tool), null))
        assertEquals(listOf("bad"), sync.sync())
        assertEquals(setOf("good"), sync.callbacks.keys)
        verify(registry, times(2)).register("good", listOf(tool))
        verify(registry).disableMissingServers(setOf("good"))
    }
}
