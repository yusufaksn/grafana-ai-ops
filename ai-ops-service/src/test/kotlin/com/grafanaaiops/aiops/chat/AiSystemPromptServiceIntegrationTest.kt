package com.grafanaaiops.aiops.chat

import com.grafanaaiops.aiops.chat.dto.CreateAiSystemPromptRequest
import com.grafanaaiops.aiops.chat.dto.UpdateAiSystemPromptRequest
import com.grafanaaiops.aiops.chat.repository.AiSystemPromptRepository
import com.grafanaaiops.aiops.chat.service.AiSystemPromptService
import com.grafanaaiops.aiops.chat.service.impl.AiSystemPromptServiceImpl
import com.grafanaaiops.aiops.common.component.SoftDeleteComponent
import com.grafanaaiops.aiops.common.config.JpaAuditingConfig
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Assertions.*
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase
import org.springframework.context.annotation.Import
import org.springframework.http.HttpStatus
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import org.testcontainers.postgresql.PostgreSQLContainer
import java.util.UUID

@Testcontainers
@DataJpaTest
@AutoConfigureTestDatabase(
    replace = AutoConfigureTestDatabase.Replace.NONE
)
@Import(
    AiSystemPromptServiceImpl::class,
    SoftDeleteComponent::class,
    JpaAuditingConfig::class
)
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class AiSystemPromptServiceIntegrationTest {

    @Autowired
    private lateinit var service: AiSystemPromptService

    @Autowired
    private lateinit var repository: AiSystemPromptRepository

    @Autowired
    private lateinit var jdbcTemplate: JdbcTemplate

    private lateinit var originalDefaultId: UUID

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
            registry.add("spring.flyway.enabled") { true }
            registry.add("spring.jpa.hibernate.ddl-auto") { "validate" }
        }
    }

    @BeforeEach
    fun setUp() {
        originalDefaultId = service.findDefault().id
    }

    @AfterEach
    fun cleanUp() {
        if (::originalDefaultId.isInitialized) {
            service.update(
                originalDefaultId,
                UpdateAiSystemPromptRequest(
                    enabled = true,
                    isDefault = true
                )
            )
        }

        jdbcTemplate.update(
            "DELETE FROM ai_system_prompts WHERE name LIKE ?",
            "IT-Prompt-%"
        )
    }

    @Test
    fun `should find seeded default system prompt`() {
        val result = service.findDefault()

        assertEquals("Default Observability Assistant", result.name)
        assertTrue(result.enabled)
        assertTrue(result.isDefault)
        assertTrue(result.content.isNotBlank())
    }

    @Test
    fun `should create system prompt`() {
        val result = createPrompt()

        assertNotNull(result.id)
        assertTrue(result.enabled)
        assertFalse(result.isDefault)
        assertEquals("Test system prompt content", result.content)
        assertNotNull(result.createdAt)
    }

    @Test
    fun `should find system prompt by id`() {
        val created = createPrompt()

        val result = service.findById(created.id)

        assertEquals(created.id, result.id)
        assertEquals(created.name, result.name)
        assertEquals(created.content, result.content)
    }

    @Test
    fun `should find all system prompts`() {
        val first = createPrompt()
        val second = createPrompt()

        val results = service.findAll()

        assertTrue(results.any { it.id == first.id })
        assertTrue(results.any { it.id == second.id })
    }

    @Test
    fun `should update system prompt`() {
        val created = createPrompt()

        val result = service.update(
            created.id,
            UpdateAiSystemPromptRequest(
                name = "IT-Prompt-Updated",
                description = "Updated description",
                content = "Updated content",
                enabled = false
            )
        )

        assertEquals("IT-Prompt-Updated", result.name)
        assertEquals("Updated description", result.description)
        assertEquals("Updated content", result.content)
        assertFalse(result.enabled)
        assertNotNull(result.updatedAt)
    }

    @Test
    fun `should reject duplicate system prompt name`() {
        val created = createPrompt()

        val exception = assertThrows(
            ResponseStatusException::class.java
        ) {
            service.create(
                CreateAiSystemPromptRequest(
                    name = created.name,
                    content = "Another prompt"
                )
            )
        }

        assertEquals(HttpStatus.CONFLICT, exception.statusCode)
    }

    @Test
    fun `should reject duplicate name on update`() {
        val first = createPrompt()
        val second = createPrompt()

        val exception = assertThrows(
            ResponseStatusException::class.java
        ) {
            service.update(
                second.id,
                UpdateAiSystemPromptRequest(
                    name = first.name
                )
            )
        }

        assertEquals(HttpStatus.CONFLICT, exception.statusCode)
    }

    @Test
    fun `should replace previous default when creating new default`() {
        val previous = service.findDefault()

        val created = createPrompt(isDefault = true)

        assertTrue(created.isDefault)
        assertEquals(created.id, service.findDefault().id)
        assertFalse(service.findById(previous.id).isDefault)
    }

    @Test
    fun `should replace default system prompt on update`() {
        val previous = service.findDefault()
        val created = createPrompt()

        val result = service.update(
            created.id,
            UpdateAiSystemPromptRequest(isDefault = true)
        )

        assertTrue(result.isDefault)
        assertEquals(created.id, service.findDefault().id)
        assertFalse(service.findById(previous.id).isDefault)
        assertEquals(
            1,
            service.findAll().count { it.isDefault }
        )
    }

    @Test
    fun `should reject disabled default system prompt`() {
        val exception = assertThrows(
            ResponseStatusException::class.java
        ) {
            createPrompt(
                enabled = false,
                isDefault = true
            )
        }

        assertEquals(HttpStatus.BAD_REQUEST, exception.statusCode)
    }

    @Test
    fun `should not disable default system prompt`() {
        val defaultPrompt = service.findDefault()

        val exception = assertThrows(
            ResponseStatusException::class.java
        ) {
            service.update(
                defaultPrompt.id,
                UpdateAiSystemPromptRequest(enabled = false)
            )
        }

        assertEquals(HttpStatus.BAD_REQUEST, exception.statusCode)
    }

    @Test
    fun `should not unset default without replacement`() {
        val defaultPrompt = service.findDefault()

        val exception = assertThrows(
            ResponseStatusException::class.java
        ) {
            service.update(
                defaultPrompt.id,
                UpdateAiSystemPromptRequest(isDefault = false)
            )
        }

        assertEquals(HttpStatus.BAD_REQUEST, exception.statusCode)
    }

    @Test
    fun `should not delete default system prompt`() {
        val defaultPrompt = service.findDefault()

        val exception = assertThrows(
            ResponseStatusException::class.java
        ) {
            service.delete(defaultPrompt.id)
        }

        assertEquals(HttpStatus.BAD_REQUEST, exception.statusCode)
    }

    @Test
    fun `should soft delete system prompt`() {
        val created = createPrompt()

        service.delete(created.id)

        val deleted = repository.findById(created.id).orElseThrow()

        assertNotNull(deleted.deletedAt)
        assertFalse(deleted.enabled)
        assertTrue(service.findAll().none { it.id == created.id })
    }

    @Test
    fun `should recreate system prompt with deleted name`() {
        val created = createPrompt()

        service.delete(created.id)

        val result = service.create(
            CreateAiSystemPromptRequest(
                name = created.name,
                content = "Recreated prompt"
            )
        )

        assertNotEquals(created.id, result.id)
        assertEquals(created.name, result.name)
    }

    @Test
    fun `should return not found for unknown system prompt`() {
        val exception = assertThrows(
            ResponseStatusException::class.java
        ) {
            service.findById(UUID.randomUUID())
        }

        assertEquals(HttpStatus.NOT_FOUND, exception.statusCode)
    }

    @Test
    fun `should return not found for deleted system prompt`() {
        val created = createPrompt()

        service.delete(created.id)

        val exception = assertThrows(
            ResponseStatusException::class.java
        ) {
            service.findById(created.id)
        }

        assertEquals(HttpStatus.NOT_FOUND, exception.statusCode)
    }

    private fun createPrompt(
        enabled: Boolean = true,
        isDefault: Boolean = false
    ) = service.create(
        CreateAiSystemPromptRequest(
            name = "IT-Prompt-${UUID.randomUUID()}",
            description = "Integration test system prompt",
            content = "Test system prompt content",
            enabled = enabled,
            isDefault = isDefault
        )
    )
}