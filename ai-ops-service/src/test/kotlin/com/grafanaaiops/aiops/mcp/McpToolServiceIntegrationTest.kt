package com.grafanaaiops.aiops.mcp

import com.grafanaaiops.aiops.common.component.CurrentUserIdProvider
import com.grafanaaiops.aiops.mcp.component.McpToolSelector
import com.grafanaaiops.aiops.mcp.dto.UpdateMcpToolStatusRequest
import com.grafanaaiops.aiops.mcp.model.McpToolEntity
import com.grafanaaiops.aiops.mcp.repository.McpToolRepository
import com.grafanaaiops.aiops.mcp.service.McpToolService
import com.grafanaaiops.aiops.mcp.service.impl.McpToolServiceImpl
import jakarta.persistence.EntityManager
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.context.annotation.Import
import org.springframework.http.HttpStatus
import org.springframework.security.access.AccessDeniedException
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.springframework.web.server.ResponseStatusException
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import org.testcontainers.postgresql.PostgreSQLContainer
import java.util.UUID

@Testcontainers
@DataJpaTest(
    properties = [
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.flyway.enabled=true"
    ]
)
@AutoConfigureTestDatabase(
    replace = AutoConfigureTestDatabase.Replace.NONE
)
@Import(
    McpToolServiceImpl::class,
    McpToolSelector::class,
    CurrentUserIdProvider::class,
    McpToolServiceIntegrationTest.SecurityTestConfig::class
)
class McpToolServiceIntegrationTest {

    @Autowired
    private lateinit var service: McpToolService

    @Autowired
    private lateinit var repository: McpToolRepository

    @Autowired
    private lateinit var selector: McpToolSelector

    @Autowired
    private lateinit var entityManager: EntityManager

    private lateinit var adminId: UUID

    @TestConfiguration
    @EnableMethodSecurity
    class SecurityTestConfig

    companion object {

        @Container
        @JvmStatic
        val postgres = PostgreSQLContainer("postgres:17")
            .withDatabaseName("ai_ops_test")
            .withUsername("test")
            .withPassword("test")

        @DynamicPropertySource
        @JvmStatic
        fun configureProperties(registry: DynamicPropertyRegistry) {
            registry.add("spring.datasource.url", postgres::getJdbcUrl)
            registry.add("spring.datasource.username", postgres::getUsername)
            registry.add("spring.datasource.password", postgres::getPassword)
        }
    }

    @BeforeEach
    fun setUp() {
        adminId = UUID.randomUUID()
        authenticate(adminId, "ADMIN")
    }

    @AfterEach
    fun cleanUp() {
        SecurityContextHolder.clearContext()
    }

    @Test
    fun `should find all MCP tools`() {
        val first = createTool()
        val second = createTool()

        entityManager.clear()

        val ids = service.findAll().map { it.id }

        assertTrue(ids.contains(first.id))
        assertTrue(ids.contains(second.id))
    }

    @Test
    fun `should find MCP tool by id`() {
        val created = createTool()

        entityManager.clear()

        val response = service.findById(created.id!!)

        assertEquals(created.id, response.id)
        assertEquals(created.name, response.name)
        assertEquals(created.description, response.description)
        assertEquals(created.inputSchema, response.inputSchema)
        assertEquals(created.annotations, response.annotations)
        assertFalse(response.enabled)
        assertTrue(response.available)
        assertEquals("SYSTEM", response.createdBy)
    }

    @Test
    fun `should enable MCP tool`() {
        val created = createTool()

        service.updateStatus(
            created.id!!,
            UpdateMcpToolStatusRequest(enabled = true)
        )

        entityManager.clear()

        val entity = repository.findById(created.id!!)
            .orElseThrow()

        assertTrue(entity.enabled)
        assertNotNull(entity.updatedAt)
        assertEquals(adminId.toString(), entity.updatedBy)
    }

    @Test
    fun `should disable MCP tool`() {
        val created = createTool(enabled = true)

        service.updateStatus(
            created.id!!,
            UpdateMcpToolStatusRequest(enabled = false)
        )

        entityManager.clear()

        val entity = repository.findById(created.id!!)
            .orElseThrow()

        assertFalse(entity.enabled)
        assertNotNull(entity.updatedAt)
        assertEquals(adminId.toString(), entity.updatedBy)
    }

    @Test
    fun `should reject enabling unavailable MCP tool`() {
        val created = createTool(
            enabled = false,
            available = false
        )

        val exception = assertThrows<ResponseStatusException> {
            service.updateStatus(
                created.id!!,
                UpdateMcpToolStatusRequest(enabled = true)
            )
        }

        assertEquals(HttpStatus.BAD_REQUEST, exception.statusCode)
    }

    @Test
    fun `should allow disabling unavailable MCP tool`() {
        val created = createTool(
            enabled = true,
            available = false
        )

        val response = service.updateStatus(
            created.id!!,
            UpdateMcpToolStatusRequest(enabled = false)
        )

        assertFalse(response.enabled)
        assertFalse(response.available)
    }

    @Test
    fun `should not update unchanged tool status`() {
        val created = createTool(enabled = false)

        service.updateStatus(
            created.id!!,
            UpdateMcpToolStatusRequest(enabled = false)
        )

        entityManager.clear()

        val entity = repository.findById(created.id!!)
            .orElseThrow()

        assertFalse(entity.enabled)
        assertNull(entity.updatedAt)
        assertNull(entity.updatedBy)
    }

    @Test
    fun `should preserve metadata when updating status`() {
        val created = createTool()

        val originalName = created.name
        val originalDescription = created.description
        val originalSchema = created.inputSchema
        val originalAnnotations = created.annotations
        val originalLastSyncedAt = created.lastSyncedAt

        service.updateStatus(
            created.id!!,
            UpdateMcpToolStatusRequest(enabled = true)
        )

        entityManager.clear()

        val entity = repository.findById(created.id!!)
            .orElseThrow()

        assertTrue(entity.enabled)
        assertEquals(originalName, entity.name)
        assertEquals(originalDescription, entity.description)
        assertEquals(originalSchema, entity.inputSchema)
        assertEquals(originalAnnotations, entity.annotations)
        assertEquals(originalLastSyncedAt, entity.lastSyncedAt)
        assertEquals("SYSTEM", entity.createdBy)
    }

    @Test
    fun `same name can be enabled independently per server`() {
        val name = UUID.randomUUID().toString()
        entityManager.createNativeQuery("""
            insert into mcp_servers (name, code, enabled, base_url_ref)
            values ('Logs', 'logs', true, 'app.mcp.servers.logs.base-url')
        """).executeUpdate()
        for (server in listOf("grafana", "logs")) {
            repository.saveAndFlush(McpToolEntity(
                name = name, serverName = server, inputSchema = emptyMap(), enabled = server == "logs"
            ))
        }
        val enabled = selector.getEnabledToolNames()
        assertTrue(name in enabled["logs"].orEmpty())
        assertFalse(name in enabled["grafana"].orEmpty())
        entityManager.createNativeQuery("update mcp_servers set enabled = false where code = 'logs'").executeUpdate()
        assertTrue(selector.getEnabledToolNames()["logs"].isNullOrEmpty())
    }

    @Test
    fun `should return only enabled and available tool names`() {
        val enabled = createTool(
            enabled = true,
            available = true
        )

        val disabled = createTool(
            enabled = false,
            available = true
        )

        val unavailable = createTool(
            enabled = true,
            available = false
        )

        entityManager.clear()

        val names = selector.getEnabledToolNames()["grafana"].orEmpty()

        assertTrue(names.contains(enabled.name))
        assertFalse(names.contains(disabled.name))
        assertFalse(names.contains(unavailable.name))
    }

    @Test
    fun `should exclude tool after admin disables it`() {
        val created = createTool(enabled = true)

        assertTrue(
            selector.getEnabledToolNames()["grafana"].orEmpty().contains(created.name)
        )

        service.updateStatus(
            created.id!!,
            UpdateMcpToolStatusRequest(enabled = false)
        )

        entityManager.clear()

        assertFalse(
            selector.getEnabledToolNames()["grafana"].orEmpty().contains(created.name)
        )
    }

    @Test
    fun `should return not found for nonexistent MCP tool`() {
        val exception = assertThrows<ResponseStatusException> {
            service.findById(UUID.randomUUID())
        }

        assertEquals(HttpStatus.NOT_FOUND, exception.statusCode)
    }

    @Test
    fun `should reject updating nonexistent MCP tool`() {
        val exception = assertThrows<ResponseStatusException> {
            service.updateStatus(
                UUID.randomUUID(),
                UpdateMcpToolStatusRequest(enabled = true)
            )
        }

        assertEquals(HttpStatus.NOT_FOUND, exception.statusCode)
    }

    @Test
    fun `should reject status update by non admin user`() {
        val created = createTool()

        authenticate(UUID.randomUUID(), "USER")

        assertThrows<AccessDeniedException> {
            service.updateStatus(
                created.id!!,
                UpdateMcpToolStatusRequest(enabled = true)
            )
        }
    }

    @Test
    fun `should allow system selector without authentication`() {
        val created = createTool(enabled = true)

        SecurityContextHolder.clearContext()

        val names = selector.getEnabledToolNames()["grafana"].orEmpty()

        assertTrue(names.contains(created.name))
    }

    private fun createTool(
        enabled: Boolean = false,
        available: Boolean = true
    ): McpToolEntity {

        val entity = repository.saveAndFlush(
            McpToolEntity(
                name = "test-${UUID.randomUUID()}",
                description = "Integration test MCP tool",
                inputSchema = mapOf(
                    "type" to "object",
                    "properties" to emptyMap<String, Any?>()
                ),
                annotations = mapOf(
                    "readOnlyHint" to true
                ),
                enabled = enabled,
                available = available,
                createdBy = "SYSTEM"
            )
        )

        entityManager.refresh(entity)

        return entity
    }

    private fun authenticate(userId: UUID, role: String) {
        val jwt = Jwt.withTokenValue("test-token")
            .header("alg", "none")
            .subject(userId.toString())
            .build()

        val authentication = JwtAuthenticationToken(
            jwt,
            listOf(SimpleGrantedAuthority("ROLE_$role"))
        )

        val context = SecurityContextHolder.createEmptyContext()
        context.authentication = authentication

        SecurityContextHolder.setContext(context)
    }
}