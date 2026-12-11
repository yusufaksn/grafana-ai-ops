package com.grafanaaiops.aiops.chat

import com.grafanaaiops.aiops.chat.dto.CreateAiUsageLimitRequest
import com.grafanaaiops.aiops.chat.dto.UpdateAiUsageLimitRequest
import com.grafanaaiops.aiops.chat.enum.UsagePeriodType
import com.grafanaaiops.aiops.chat.repository.AiUsageLimitEntityRepository
import com.grafanaaiops.aiops.chat.service.AiUsageLimitService
import com.grafanaaiops.aiops.chat.service.impl.AiUsageLimitServiceImpl
import com.grafanaaiops.aiops.common.component.SoftDeleteComponent
import com.grafanaaiops.aiops.common.config.JpaAuditingConfig
import jakarta.persistence.EntityManager
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase
import org.springframework.context.annotation.Import
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.HttpStatus
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.context.SecurityContextHolder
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
    AiUsageLimitServiceImpl::class,
    SoftDeleteComponent::class,
    JpaAuditingConfig::class
)
class AiUsageLimitServiceIntegrationTest {

    @Autowired
    private lateinit var service: AiUsageLimitService

    @Autowired
    private lateinit var repository: AiUsageLimitEntityRepository

    @Autowired
    private lateinit var entityManager: EntityManager

    @Autowired
    private lateinit var jdbcTemplate: JdbcTemplate

    private lateinit var userId: UUID
    private lateinit var modelId: UUID

    companion object {

        @Container
        @JvmField
        val postgres = PostgreSQLContainer("postgres:17")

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
        userId = UUID.randomUUID()
        modelId = UUID.randomUUID()
        val providerId = UUID.randomUUID()

        jdbcTemplate.update(
            """
            INSERT INTO users (
                id, username, email, password,
                first_name, last_name, role,
                enabled, created_at, updated_at
            )
            VALUES (?, ?, ?, ?, ?, ?, 'ADMIN', TRUE, NOW(), NOW())
            """.trimIndent(),
            userId,
            "test-$userId",
            "$userId@example.com",
            "encoded-password",
            "Test",
            "Admin"
        )

        jdbcTemplate.update(
            """
            INSERT INTO ai_providers (id, name, code)
            VALUES (?, ?, ?)
            """.trimIndent(),
            providerId,
            "Test Provider",
            "test-$providerId"
        )

        jdbcTemplate.update(
            """
            INSERT INTO ai_models (
                id, provider_id, name, display_name
            )
            VALUES (?, ?, ?, ?)
            """.trimIndent(),
            modelId,
            providerId,
            "test-model",
            "Test Model"
        )

        SecurityContextHolder.getContext().authentication =
            UsernamePasswordAuthenticationToken(
                userId.toString(),
                null,
                listOf(SimpleGrantedAuthority("ROLE_ADMIN"))
            )
    }

    @AfterEach
    fun tearDown() {
        SecurityContextHolder.clearContext()
    }

    @Test
    fun `should create usage limit`() {
        val response = service.save(createRequest())

        flushAndClear()

        val entity = repository.findById(response.id).orElseThrow()

        assertEquals(userId, entity.userId)
        assertEquals(modelId, entity.modelId)
        assertEquals(UsagePeriodType.DAILY, entity.periodType)
        assertEquals(10000L, entity.tokenLimit)
        assertNotNull(entity.createdAt)
        assertEquals(userId, entity.createdBy)
    }

    @Test
    fun `should update token limit`() {
        val response = service.save(createRequest())

        service.update(
            response.id,
            UpdateAiUsageLimitRequest(tokenLimit = 25000L)
        )

        flushAndClear()

        val entity = repository.findById(response.id).orElseThrow()

        assertEquals(25000L, entity.tokenLimit)
        assertEquals(userId, entity.updatedBy)
        assertNotNull(entity.updatedAt)
    }

    @Test
    fun `should reject duplicate usage limit`() {
        service.save(createRequest())

        val exception = assertThrows<ResponseStatusException> {
            service.save(createRequest())
        }

        assertEquals(HttpStatus.CONFLICT, exception.statusCode)
    }

    @Test
    fun `should allow daily and monthly limits for same model`() {
        service.save(createRequest(UsagePeriodType.DAILY))
        service.save(createRequest(UsagePeriodType.MONTHLY))

        flushAndClear()

        val limits = service.findAllByUserId(userId)

        assertEquals(2, limits.size)
    }

    @Test
    fun `should find limits by user and model`() {
        val response = service.save(createRequest())

        flushAndClear()

        assertEquals(response.id, service.findById(response.id).id)
        assertEquals(1, service.findAllByUserId(userId).size)
        assertEquals(1, service.findAllByModelId(modelId).size)
        assertTrue(service.findAll().any { it.id == response.id })
    }

    @Test
    fun `should soft delete usage limit`() {
        val response = service.save(createRequest())

        service.deleteById(response.id)

        flushAndClear()

        val entity = repository.findById(response.id).orElseThrow()

        assertNotNull(entity.deletedAt)
        assertEquals(userId, entity.deletedBy)
        assertTrue(service.findAllByUserId(userId).isEmpty())

        val exception = assertThrows<ResponseStatusException> {
            service.findById(response.id)
        }

        assertEquals(HttpStatus.NOT_FOUND, exception.statusCode)
    }

    @Test
    fun `should recreate usage limit after soft delete`() {
        val first = service.save(createRequest())

        service.deleteById(first.id)

        flushAndClear()

        val second = service.save(createRequest())

        assertNotEquals(first.id, second.id)
        assertEquals(1, service.findAllByUserId(userId).size)
    }

    @Test
    fun `should reject duplicate usage limit at database level`() {
        service.save(createRequest())

        assertThrows<DataIntegrityViolationException> {
            repository.saveAndFlush(createRequest().toEntity())
        }
    }

    @Test
    fun `should reject invalid foreign key`() {
        val entity = createRequest().toEntity().apply {
            modelId = UUID.randomUUID()
        }

        assertThrows<DataIntegrityViolationException> {
            repository.saveAndFlush(entity)
        }
    }

    private fun createRequest(
        periodType: UsagePeriodType = UsagePeriodType.DAILY
    ) = CreateAiUsageLimitRequest(
        userId = userId,
        modelId = modelId,
        periodType = periodType,
        tokenLimit = 10000L
    )

    private fun flushAndClear() {
        entityManager.flush()
        entityManager.clear()
    }
}