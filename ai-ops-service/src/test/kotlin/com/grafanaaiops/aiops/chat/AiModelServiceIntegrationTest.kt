package com.grafanaaiops.aiops.chat

import com.grafanaaiops.aiops.chat.dto.CreateAiModelRequest
import com.grafanaaiops.aiops.chat.dto.CreateAiProviderRequest
import com.grafanaaiops.aiops.chat.dto.UpdateAiModelRequest
import com.grafanaaiops.aiops.chat.repository.AiModelRepository
import com.grafanaaiops.aiops.chat.service.AiModelService
import com.grafanaaiops.aiops.chat.service.AiProviderService
import com.grafanaaiops.aiops.chat.service.impl.AiModelServiceImpl
import com.grafanaaiops.aiops.chat.service.impl.AiProviderServiceImpl
import com.grafanaaiops.aiops.common.component.SoftDeleteComponent
import com.grafanaaiops.aiops.common.config.JpaAuditingConfig
import jakarta.persistence.EntityManager
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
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
    AiModelServiceImpl::class,
    AiProviderServiceImpl::class,
    SoftDeleteComponent::class,
    JpaAuditingConfig::class
)
class AiModelServiceIntegrationTest {

    @Autowired
    private lateinit var service: AiModelService

    @Autowired
    private lateinit var providerService: AiProviderService

    @Autowired
    private lateinit var repository: AiModelRepository

    @Autowired
    private lateinit var entityManager: EntityManager

    private lateinit var providerId: UUID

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
        clearSeedData()

        providerId = providerService.create(
            CreateAiProviderRequest(
                name = "OpenAI",
                code = "openai",
                apiKeyRef = "OPENAI_API_KEY"
            )
        ).id
    }

    private fun clearSeedData() {
        entityManager.createNativeQuery(
            """
        UPDATE ai_models
        SET deleted_at = NOW(),
            enabled = FALSE,
            is_default = FALSE
        WHERE deleted_at IS NULL
        """.trimIndent()
        ).executeUpdate()

        entityManager.createNativeQuery(
            """
        UPDATE ai_providers
        SET deleted_at = NOW(),
            enabled = FALSE
        WHERE deleted_at IS NULL
        """.trimIndent()
        ).executeUpdate()

        entityManager.clear()
    }

    @Test
    fun `should create model`() {
        val response = createModel()

        entityManager.clear()

        val entity = repository.findById(response.id)
            .orElseThrow()

        assertEquals(providerId, entity.providerId)
        assertEquals("gpt-5-mini", entity.name)
        assertEquals("GPT-5 Mini", entity.displayName)
        assertTrue(entity.enabled)
        assertFalse(entity.isDefault)
        assertNotNull(entity.createdAt)
        assertNull(entity.deletedAt)
    }

    @Test
    fun `should find model by id`() {
        val created = createModel()

        entityManager.clear()

        val response = service.findById(created.id)

        assertEquals(created.id, response.id)
        assertEquals(created.name, response.name)
        assertEquals(created.providerId, response.providerId)
    }

    @Test
    fun `should find all models`() {
        val first = createModel()

        val second = createModel(
            name = "gpt-5",
            displayName = "GPT-5"
        )

        entityManager.clear()

        val ids = service.findAll().map { it.id }

        assertTrue(ids.contains(first.id))
        assertTrue(ids.contains(second.id))
    }

    @Test
    fun `should update model`() {
        val created = createModel()

        service.update(
            created.id,
            UpdateAiModelRequest(
                displayName = "GPT-5 Mini Updated",
                enabled = false
            )
        )

        entityManager.clear()

        val entity = repository.findById(created.id)
            .orElseThrow()

        assertEquals("GPT-5 Mini Updated", entity.displayName)
        assertEquals("gpt-5-mini", entity.name)
        assertEquals(providerId, entity.providerId)
        assertFalse(entity.enabled)
        assertNotNull(entity.updatedAt)
    }

    @Test
    fun `should reject duplicate model name for same provider`() {
        createModel()

        val exception = assertThrows<ResponseStatusException> {
            createModel()
        }

        assertEquals(HttpStatus.CONFLICT, exception.statusCode)
    }

    @Test
    fun `should reject duplicate model name on update`() {
        createModel()

        val second = createModel(
            name = "gpt-5",
            displayName = "GPT-5"
        )

        val exception = assertThrows<ResponseStatusException> {
            service.update(
                second.id,
                UpdateAiModelRequest(name = "gpt-5-mini")
            )
        }

        assertEquals(HttpStatus.CONFLICT, exception.statusCode)
    }

    @Test
    fun `should allow same model name for different providers`() {
        val secondProvider = providerService.create(
            CreateAiProviderRequest(
                name = "Anthropic",
                code = "anthropic"
            )
        )

        val first = createModel()

        val second = createModel(
            providerId = secondProvider.id
        )

        assertNotEquals(first.id, second.id)
        assertEquals(first.name, second.name)
        assertNotEquals(first.providerId, second.providerId)
    }

    @Test
    fun `should reject nonexistent provider`() {
        val exception = assertThrows<ResponseStatusException> {
            createModel(providerId = UUID.randomUUID())
        }

        assertEquals(HttpStatus.NOT_FOUND, exception.statusCode)
    }

    @Test
    fun `should reject deleted provider`() {
        providerService.delete(providerId)

        val exception = assertThrows<ResponseStatusException> {
            createModel()
        }

        assertEquals(HttpStatus.NOT_FOUND, exception.statusCode)
    }

    @Test
    fun `should create default model`() {
        val response = createModel(isDefault = true)

        entityManager.clear()

        val entity = repository.findById(response.id)
            .orElseThrow()

        assertTrue(entity.isDefault)
        assertTrue(entity.enabled)
    }

    @Test
    fun `should reject second default model`() {
        createModel(isDefault = true)

        val exception = assertThrows<ResponseStatusException> {
            createModel(
                name = "gpt-5",
                displayName = "GPT-5",
                isDefault = true
            )
        }

        assertEquals(HttpStatus.CONFLICT, exception.statusCode)
    }

    @Test
    fun `should reject disabled default model`() {
        val exception = assertThrows<ResponseStatusException> {
            createModel(
                enabled = false,
                isDefault = true
            )
        }

        assertEquals(HttpStatus.BAD_REQUEST, exception.statusCode)
    }

    @Test
    fun `should reject default model for disabled provider`() {
        val provider = providerService.create(
            CreateAiProviderRequest(
                name = "Anthropic",
                code = "anthropic",
                enabled = false
            )
        )

        val exception = assertThrows<ResponseStatusException> {
            createModel(
                providerId = provider.id,
                isDefault = true
            )
        }

        assertEquals(HttpStatus.BAD_REQUEST, exception.statusCode)
    }

    @Test
    fun `should reject disabling default model`() {
        val created = createModel(isDefault = true)

        val exception = assertThrows<ResponseStatusException> {
            service.update(
                created.id,
                UpdateAiModelRequest(enabled = false)
            )
        }

        assertEquals(HttpStatus.BAD_REQUEST, exception.statusCode)
    }

    @Test
    fun `should soft delete model`() {
        val created = createModel(isDefault = true)

        service.delete(created.id)

        entityManager.clear()

        val entity = repository.findById(created.id)
            .orElseThrow()

        assertNotNull(entity.deletedAt)
        assertFalse(entity.enabled)
        assertFalse(entity.isDefault)

        assertTrue(
            service.findAll().none { it.id == created.id }
        )

        val exception = assertThrows<ResponseStatusException> {
            service.findById(created.id)
        }

        assertEquals(HttpStatus.NOT_FOUND, exception.statusCode)
    }

    @Test
    fun `should allow recreating soft deleted model`() {
        val created = createModel()

        service.delete(created.id)

        val recreated = createModel()

        assertNotEquals(created.id, recreated.id)
        assertEquals(created.name, recreated.name)
    }

    @Test
    fun `should return not found for nonexistent model`() {
        val exception = assertThrows<ResponseStatusException> {
            service.findById(UUID.randomUUID())
        }

        assertEquals(HttpStatus.NOT_FOUND, exception.statusCode)
    }

    private fun createModel(
        providerId: UUID = this.providerId,
        name: String = "gpt-5-mini",
        displayName: String = "GPT-5 Mini",
        enabled: Boolean = true,
        isDefault: Boolean = false
    ) = service.create(
        CreateAiModelRequest(
            providerId = providerId,
            name = name,
            displayName = displayName,
            enabled = enabled,
            isDefault = isDefault
        )
    )
}