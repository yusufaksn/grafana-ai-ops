package com.grafanaaiops.aiops.mcp

import com.grafanaaiops.aiops.chat.api.ChatController
import com.grafanaaiops.aiops.chat.conversation.service.AiConversationService
import com.grafanaaiops.aiops.chat.conversation.service.AiMessageService
import com.grafanaaiops.aiops.chat.conversation.dto.CreateAiConversationRequest
import com.grafanaaiops.aiops.chat.conversation.enum.MessageRole
import com.grafanaaiops.aiops.chat.service.McpChatToolService
import org.springframework.web.server.ResponseStatusException
import com.grafanaaiops.aiops.mcp.api.McpServerController
import com.grafanaaiops.aiops.mcp.dto.McpServerRequest
import com.grafanaaiops.aiops.mcp.dto.UpdateMcpToolStatusRequest
import com.grafanaaiops.aiops.mcp.service.McpToolService
import com.sun.net.httpserver.HttpServer
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.security.access.AccessDeniedException
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import org.testcontainers.postgresql.PostgreSQLContainer
import tools.jackson.databind.json.JsonMapper
import java.net.InetSocketAddress
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger

@Testcontainers
@SpringBootTest(properties = [
    "ADMIN_SEED_ENABLED=false",
    "JWT_SECRET=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
    "app.mcp.servers.grafana.api-key=test-key",
    "app.mcp.servers.logs.api-key=test-key"
])
class McpServerIntegrationTest {
    @Autowired lateinit var admin: McpServerController
    @Autowired lateinit var tools: McpToolService
    @Autowired lateinit var controller: ChatController
    @Autowired lateinit var chat: McpChatToolService
    @Autowired lateinit var conversations: AiConversationService
    @Autowired lateinit var messages: AiMessageService
    @Autowired lateinit var jdbc: JdbcTemplate

    companion object {
        @Container @JvmStatic
        val postgres = PostgreSQLContainer("postgres:17")
        private val json = JsonMapper.builder().build()
        private val requests = AtomicInteger()
        private val http = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply {
            createContext("/mcp") { exchange ->
                exchange.use {
                    if (it.requestMethod != "POST" || it.requestHeaders.getFirst("Authorization") != "Bearer test-key") {
                        it.sendResponseHeaders(403, -1)
                        return@use
                    }
                    requests.incrementAndGet()
                    val body = json.readTree(it.requestBody)
                    val result = when (body["method"].asString()) {
                        "initialize" -> """{"protocolVersion":"2025-06-18","capabilities":{"tools":{}},"serverInfo":{"name":"fixture","version":"1"}}"""
                        "tools/list" -> """{"tools":[{"name":"search","description":"Search","inputSchema":{"type":"object","properties":{}}}]}"""
                        "tools/call" -> """{"content":[{"type":"text","text":"found"}]}"""
                        else -> {
                            it.sendResponseHeaders(202, -1)
                            return@use
                        }
                    }
                    val bytes = """{"jsonrpc":"2.0","id":${body["id"]},"result":$result}""".toByteArray()
                    it.responseHeaders.add("Content-Type", "application/json")
                    it.sendResponseHeaders(200, bytes.size.toLong())
                    it.responseBody.write(bytes)
                }
            }
            start()
        }

        @JvmStatic @DynamicPropertySource
        fun properties(registry: DynamicPropertyRegistry) {
            registry.add("spring.datasource.url", postgres::getJdbcUrl)
            registry.add("spring.datasource.username", postgres::getUsername)
            registry.add("spring.datasource.password", postgres::getPassword)
            for (code in listOf("grafana", "logs")) {
                registry.add("app.mcp.servers.$code.base-url") { "http://127.0.0.1:${http.address.port}" }
            }
        }

        @JvmStatic @AfterAll
        fun stop() = http.stop(0)
    }

    @AfterEach
    fun clear() = SecurityContextHolder.clearContext()

    @Test
    fun `admin controls server access for all users without restarting the application`() {
        val id = UUID.randomUUID()
        jdbc.update("""
            insert into users (id, username, email, password, first_name, last_name, role)
            values (?, 'admin-test', 'admin@example.invalid', 'unused', 'Admin', 'Test', 'ADMIN')
        """, id)
        authenticate(id, "ADMIN")
        assertTrue(admin.list().data!!.single().connected)
        val request = McpServerRequest("Logs", "logs", "app.mcp.servers.logs.base-url", "app.mcp.servers.logs.api-key")
        val count = requests.get()
        val server = admin.create(request).data!!
        assertFalse(server.connected)
        assertEquals(count, requests.get())
        val active = request.copy(enabled = true)
        assertTrue(admin.update(server.id, active).data!!.connected)
        val tool = tools.findAll().single { it.serverName == "logs" }
        assertFalse(tool.enabled)
        tools.updateStatus(tool.id, UpdateMcpToolStatusRequest(true))
        repeat(2) {
            authenticate(UUID.randomUUID(), "USER")
            assertThrows(AccessDeniedException::class.java) { admin.update(server.id, request) }
            assertEquals(server.id, controller.servers().data!!.single { it.available }.id)
            assertEquals("logs__search", chat.select(server.id).single().toolDefinition.name())
            assertTrue(chat.select(server.id).single().call("{}").contains("found"))
        }
        authenticate(id, "ADMIN")
        val conversation = conversations.create(CreateAiConversationRequest("first", server.id))
        assertEquals(server.id, conversations.findAll().single().mcpServerId)
        val model = jdbc.queryForObject("select id from ai_models limit 1", UUID::class.java)!!
        messages.record(id, conversation.id, model, MessageRole.USER, "first", server.id)
        messages.record(id, conversation.id, model, MessageRole.ASSISTANT, "reply", server.id)
        messages.record(id, conversation.id, model, MessageRole.USER, "other", null)
        assertNull(conversations.findById(conversation.id).mcpServerId)
        assertEquals(listOf("first", "reply"), messages.getHistory(id, conversation.id, server.id).map { it.content })
        assertEquals(listOf("other"), messages.getHistory(id, conversation.id).map { it.content })
        assertEquals(listOf(server.id, server.id, null), conversations.messages(conversation.id).map { it.mcpServerId })
        authenticate(UUID.randomUUID(), "USER")
        assertThrows(ResponseStatusException::class.java) { conversations.messages(conversation.id) }
        authenticate(id, "ADMIN")
        admin.update(server.id, request)
        assertThrows(ResponseStatusException::class.java) { chat.select(server.id) }
        admin.update(server.id, active)
        assertEquals(1, chat.select(server.id).size)
        admin.delete(server.id)
        assertEquals(server.id, conversations.messages(conversation.id).first().mcpServerId)
        assertThrows(ResponseStatusException::class.java) { chat.select(server.id) }
        assertEquals("grafana", admin.list().data!!.single().code)
        assertTrue(tools.findAll().none { it.serverName == "logs" })
        admin.create(active)
        assertFalse(tools.findAll().single { it.serverName == "logs" }.enabled)
        assertThrows(ResponseStatusException::class.java) { chat.select(server.id) }
    }

    private fun authenticate(id: UUID, role: String) {
        val jwt = Jwt.withTokenValue("test").header("alg", "none").subject(id.toString()).build()
        SecurityContextHolder.getContext().authentication =
            JwtAuthenticationToken(jwt, listOf(SimpleGrantedAuthority("ROLE_$role")))
    }
}
