package com.grafanaaiops.aiops.chat

import com.grafanaaiops.aiops.chat.dto.CreateAiProviderRequest
import com.grafanaaiops.aiops.chat.dto.UpdateAiProviderRequest
import com.grafanaaiops.aiops.chat.repository.AiProviderRepository
import com.grafanaaiops.aiops.chat.service.AiProviderService
import com.grafanaaiops.aiops.chat.service.impl.AiProviderServiceImpl
import com.grafanaaiops.aiops.common.component.SoftDeleteComponent
import com.grafanaaiops.aiops.common.config.JpaAuditingConfig
import jakarta.persistence.EntityManager
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase
import org.springframework.context.annotation.Import
import org.springframework.http.HttpStatus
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
    AiProviderServiceImpl::class,
    SoftDeleteComponent::class,
    JpaAuditingConfig::class
)
class AiProviderServiceIntegrationTest {

    @Autowired
    private lateinit var service: AiProviderService

    @Autowired
    private lateinit var repository: AiProviderRepository

    @Autowired
    private lateinit var entityManager: EntityManager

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

    @Test
    fun `should create provider`() {
        val code = generateCode()
        val name = "Test Provider $code"

        val response = service.create(
            CreateAiProviderRequest(
                name = name,
                code = code,
                enabled = true,
                apiKeyRef = "OPENAI_API_KEY"
            )
        )

        entityManager.clear()

        val entity = repository.findById(response.id)
            .orElseThrow()

        assertEquals(name, entity.name)
        assertEquals(code, entity.code)
        assertEquals("OPENAI_API_KEY", entity.apiKeyRef)
        assertTrue(entity.enabled)
        assertNotNull(entity.createdAt)
        assertNull(entity.deletedAt)
    }

    @Test
    fun `should find provider by id`() {
        val created = createProvider()

        entityManager.clear()

        val response = service.findById(created.id)

        assertEquals(created.id, response.id)
        assertEquals(created.name, response.name)
        assertEquals(created.code, response.code)
    }

    @Test
    fun `should find all providers`() {
        val openai = createProvider()

        val anthropic = createProvider(
            apiKeyRef = "ANTHROPIC_API_KEY"
        )

        entityManager.clear()

        val responses = service.findAll()
        val ids = responses.map { it.id }

        assertTrue(ids.contains(openai.id))
        assertTrue(ids.contains(anthropic.id))
    }

    @Test
    fun `should update provider`() {
        val created = createProvider()

        service.update(
            created.id,
            UpdateAiProviderRequest(
                name = "OpenAI Updated",
                enabled = false
            )
        )

        entityManager.clear()

        val entity = repository.findById(created.id)
            .orElseThrow()

        assertEquals("OpenAI Updated", entity.name)
        assertEquals(created.code, entity.code)
        assertEquals("OPENAI_API_KEY", entity.apiKeyRef)
        assertFalse(entity.enabled)
        assertNotNull(entity.updatedAt)
    }

    @Test
    fun `should reject duplicate provider code`() {
        val created = createProvider()

        val exception = assertThrows<ResponseStatusException> {
            createProvider(code = created.code)
        }

        assertEquals(HttpStatus.CONFLICT, exception.statusCode)
    }

    @Test
    fun `should reject duplicate provider code on update`() {
        val openai = createProvider()
        val anthropic = createProvider()

        val exception = assertThrows<ResponseStatusException> {
            service.update(
                anthropic.id,
                UpdateAiProviderRequest(
                    code = openai.code
                )
            )
        }

        assertEquals(HttpStatus.CONFLICT, exception.statusCode)
    }

    @Test
    fun `should soft delete provider`() {
        val created = createProvider()

        service.delete(created.id)

        entityManager.clear()

        val entity = repository.findById(created.id)
            .orElseThrow()

        assertNotNull(entity.deletedAt)
        assertFalse(entity.enabled)

        assertTrue(
            service.findAll().none { it.id == created.id }
        )

        val exception = assertThrows<ResponseStatusException> {
            service.findById(created.id)
        }

        assertEquals(HttpStatus.NOT_FOUND, exception.statusCode)
    }

    @Test
    fun `should return not found for nonexistent provider`() {
        val exception = assertThrows<ResponseStatusException> {
            service.findById(UUID.randomUUID())
        }

        assertEquals(HttpStatus.NOT_FOUND, exception.statusCode)
    }

    @Test
    fun `should allow recreating soft deleted provider`() {
        val created = createProvider()

        service.delete(created.id)

        val recreated = createProvider(code = created.code)

        assertNotEquals(created.id, recreated.id)
        assertEquals(created.code, recreated.code)
    }

    private fun generateCode(): String =
        "test-${UUID.randomUUID()}"

    private fun createProvider(
        code: String = generateCode(),
        apiKeyRef: String = "OPENAI_API_KEY"
    ) = service.create(
        CreateAiProviderRequest(
            name = "Test Provider $code",
            code = code,
            enabled = true,
            apiKeyRef = apiKeyRef
        )
    )
}