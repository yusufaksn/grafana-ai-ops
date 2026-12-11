package com.grafanaaiops.aiops.users

import com.grafanaaiops.aiops.common.component.SoftDeleteComponent
import com.grafanaaiops.aiops.users.dto.CreateUserRequest
import com.grafanaaiops.aiops.users.dto.UpdateUserRequest
import com.grafanaaiops.aiops.users.enum.UserRole
import com.grafanaaiops.aiops.users.model.UserEntity
import com.grafanaaiops.aiops.users.repository.UserRepository
import com.grafanaaiops.aiops.users.service.impl.UserServiceImpl
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.Mockito.*
import org.springframework.http.HttpStatus
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.web.server.ResponseStatusException
import java.time.Instant
import java.util.UUID

class UserServiceImplTest {

    private lateinit var userRepository: UserRepository
    private lateinit var passwordEncoder: PasswordEncoder
    private lateinit var softDeleteComponent: SoftDeleteComponent
    private lateinit var userService: UserServiceImpl

    @BeforeEach
    fun setUp() {
        userRepository = mock(UserRepository::class.java)
        passwordEncoder = mock(PasswordEncoder::class.java)
        softDeleteComponent = mock(SoftDeleteComponent::class.java)

        userService = UserServiceImpl(
            userRepository,
            passwordEncoder,
            softDeleteComponent
        )
    }

    @Test
    fun `should create user successfully`() {
        val request = createRequest()
        val id = UUID.randomUUID()

        `when`(passwordEncoder.encode(request.password))
            .thenReturn("encoded-password")

        `when`(
            userRepository.saveAndFlush(
                any(UserEntity::class.java) ?: createUser()
            )
        ).thenAnswer { invocation ->
            invocation.getArgument<UserEntity>(0).apply {
                this.id = id
                createdAt = Instant.now()
                updatedAt = Instant.now()

                assertEquals("encoded-password", password)
            }
        }

        val response = userService.saveUser(request)

        assertEquals(id, response.id)
        assertEquals(request.username, response.username)
        assertEquals(request.email, response.email)
        assertEquals(UserRole.USER, response.role)
        assertTrue(response.enabled)

        verify(passwordEncoder).encode(request.password)
    }

    @Test
    fun `should throw conflict when username already exists`() {
        val request = createRequest()

        `when`(userRepository.existsByUsername(request.username))
            .thenReturn(true)

        val exception = assertThrows<ResponseStatusException> {
            userService.saveUser(request)
        }

        assertEquals(HttpStatus.CONFLICT, exception.statusCode)
        assertEquals("Username already in use", exception.reason)

        verifyNoInteractions(passwordEncoder)
    }

    @Test
    fun `should throw conflict when email already exists`() {
        val request = createRequest()

        `when`(userRepository.existsByEmail(request.email))
            .thenReturn(true)

        val exception = assertThrows<ResponseStatusException> {
            userService.saveUser(request)
        }

        assertEquals(HttpStatus.CONFLICT, exception.statusCode)
        assertEquals("Email already in use", exception.reason)

        verifyNoInteractions(passwordEncoder)
    }

    @Test
    fun `should reject password exceeding 72 bytes`() {
        val request = createRequest(
            password = "a".repeat(73)
        )

        val exception = assertThrows<ResponseStatusException> {
            userService.saveUser(request)
        }

        assertEquals(HttpStatus.BAD_REQUEST, exception.statusCode)
        assertEquals(
            "Password must not exceed 72 bytes",
            exception.reason
        )

        verifyNoInteractions(passwordEncoder)
    }

    @Test
    fun `should reject multibyte password exceeding 72 bytes`() {
        val request = createRequest(
            password = "ş".repeat(37)
        )

        val exception = assertThrows<ResponseStatusException> {
            userService.saveUser(request)
        }

        assertEquals(HttpStatus.BAD_REQUEST, exception.statusCode)

        verifyNoInteractions(passwordEncoder)
    }

    @Test
    fun `should update user successfully`() {
        val user = createUser()
        val id = requireNotNull(user.id)

        val request = UpdateUserRequest(
            firstName = "Updated",
            lastName = "User"
        )

        mockExistingUser(user)

        `when`(userRepository.saveAndFlush(user))
            .thenReturn(user)

        val response = userService.updateUser(id, request)

        assertEquals("Updated", response.firstName)
        assertEquals("User", response.lastName)
        assertEquals("encoded-password", user.password)

        verify(userRepository).saveAndFlush(user)
        verifyNoInteractions(passwordEncoder)
    }

    @Test
    fun `should encode password when password is updated`() {
        val user = createUser()
        val id = requireNotNull(user.id)

        val request = UpdateUserRequest(
            password = "new-password"
        )

        mockExistingUser(user)

        `when`(passwordEncoder.encode("new-password"))
            .thenReturn("new-encoded-password")

        `when`(userRepository.saveAndFlush(user))
            .thenReturn(user)

        userService.updateUser(id, request)

        assertEquals("new-encoded-password", user.password)

        verify(passwordEncoder).encode("new-password")
        verify(userRepository).saveAndFlush(user)
    }

    @Test
    fun `should throw not found when updating nonexistent user`() {
        val id = UUID.randomUUID()

        val exception = assertThrows<ResponseStatusException> {
            userService.updateUser(
                id,
                UpdateUserRequest(firstName = "Updated")
            )
        }

        assertEquals(HttpStatus.NOT_FOUND, exception.statusCode)
    }

    @Test
    fun `should throw conflict when updating to existing username`() {
        val user = createUser()
        val id = requireNotNull(user.id)

        mockExistingUser(user)

        `when`(
            userRepository.existsByUsernameAndIdNot(
                "existing-user",
                id
            )
        ).thenReturn(true)

        val exception = assertThrows<ResponseStatusException> {
            userService.updateUser(
                id,
                UpdateUserRequest(username = "existing-user")
            )
        }

        assertEquals(HttpStatus.CONFLICT, exception.statusCode)
        assertEquals("Username already in use", exception.reason)
    }

    @Test
    fun `should throw conflict when updating to existing email`() {
        val user = createUser()
        val id = requireNotNull(user.id)

        mockExistingUser(user)

        `when`(
            userRepository.existsByEmailAndIdNot(
                "existing@example.com",
                id
            )
        ).thenReturn(true)

        val exception = assertThrows<ResponseStatusException> {
            userService.updateUser(
                id,
                UpdateUserRequest(
                    email = "existing@example.com"
                )
            )
        }

        assertEquals(HttpStatus.CONFLICT, exception.statusCode)
        assertEquals("Email already in use", exception.reason)
    }

    @Test
    fun `should not disable last active admin`() {
        val admin = createUser(role = UserRole.ADMIN)
        val id = requireNotNull(admin.id)

        mockExistingUser(admin, listOf(admin))

        val exception = assertThrows<ResponseStatusException> {
            userService.updateUser(
                id,
                UpdateUserRequest(enabled = false)
            )
        }

        assertEquals(HttpStatus.CONFLICT, exception.statusCode)
        assertTrue(admin.enabled)
    }

    @Test
    fun `should not change role of last active admin`() {
        val admin = createUser(role = UserRole.ADMIN)
        val id = requireNotNull(admin.id)

        mockExistingUser(admin, listOf(admin))

        val exception = assertThrows<ResponseStatusException> {
            userService.updateUser(
                id,
                UpdateUserRequest(role = UserRole.USER)
            )
        }

        assertEquals(HttpStatus.CONFLICT, exception.statusCode)
        assertEquals(UserRole.ADMIN, admin.role)
    }

    @Test
    fun `should disable admin when another active admin exists`() {
        val admin = createUser(role = UserRole.ADMIN)
        val anotherAdmin = createUser(role = UserRole.ADMIN)
        val id = requireNotNull(admin.id)

        mockExistingUser(admin, listOf(admin, anotherAdmin))

        `when`(userRepository.saveAndFlush(admin))
            .thenReturn(admin)

        val response = userService.updateUser(
            id,
            UpdateUserRequest(enabled = false)
        )

        assertFalse(response.enabled)
    }

    @Test
    fun `should return all non deleted users`() {
        val users = listOf(
            createUser(),
            createUser()
        )

        `when`(userRepository.findAllByDeletedAtIsNull())
            .thenReturn(users)

        val response = userService.findAll()

        assertEquals(2, response.size)
        assertEquals(
            users.map { it.id },
            response.map { it.id }
        )

        verify(userRepository).findAllByDeletedAtIsNull()
    }

    @Test
    fun `should return empty list when no users exist`() {
        `when`(userRepository.findAllByDeletedAtIsNull())
            .thenReturn(emptyList())

        assertTrue(userService.findAll().isEmpty())
    }

    @Test
    fun `should soft delete user successfully`() {
        val user = createUser()
        val id = requireNotNull(user.id)

        mockExistingUser(user)

        userService.deleteById(id)

        assertFalse(user.enabled)

        verify(softDeleteComponent).delete(user)
        verify(userRepository, never()).delete(user)
    }

    @Test
    fun `should throw not found when deleting nonexistent user`() {
        val id = UUID.randomUUID()

        val exception = assertThrows<ResponseStatusException> {
            userService.deleteById(id)
        }

        assertEquals(HttpStatus.NOT_FOUND, exception.statusCode)

        verifyNoInteractions(softDeleteComponent)
    }

    @Test
    fun `should not delete last active admin`() {
        val admin = createUser(role = UserRole.ADMIN)
        val id = requireNotNull(admin.id)

        mockExistingUser(admin, listOf(admin))

        val exception = assertThrows<ResponseStatusException> {
            userService.deleteById(id)
        }

        assertEquals(HttpStatus.CONFLICT, exception.statusCode)
        assertTrue(admin.enabled)
        assertNull(admin.deletedAt)

        verifyNoInteractions(softDeleteComponent)
    }

    @Test
    fun `should delete admin when another active admin exists`() {
        val admin = createUser(role = UserRole.ADMIN)
        val anotherAdmin = createUser(role = UserRole.ADMIN)
        val id = requireNotNull(admin.id)

        mockExistingUser(admin, listOf(admin, anotherAdmin))

        userService.deleteById(id)

        assertFalse(admin.enabled)

        verify(softDeleteComponent).delete(admin)
    }

    private fun mockExistingUser(
        user: UserEntity,
        activeAdmins: List<UserEntity> = emptyList()
    ) {
        `when`(
            userRepository.findActiveUsersByRoleForUpdate(
                UserRole.ADMIN
            )
        ).thenReturn(activeAdmins)

        `when`(
            userRepository.findByIdAndDeletedAtIsNull(
                requireNotNull(user.id)
            )
        ).thenReturn(user)
    }

    private fun createRequest(
        password: String = "password123"
    ): CreateUserRequest {
        return CreateUserRequest(
            username = "test-user",
            email = "test@example.com",
            password = password,
            firstName = "Test",
            lastName = "User",
            role = UserRole.USER,
            enabled = true
        )
    }

    private fun createUser(
        role: UserRole = UserRole.USER,
        enabled: Boolean = true
    ): UserEntity {
        return UserEntity(
            username = "test-user",
            email = "test@example.com",
            password = "encoded-password",
            firstName = "Test",
            lastName = "User",
            role = role,
            enabled = enabled
        ).apply {
            id = UUID.randomUUID()
            createdAt = Instant.now()
            updatedAt = Instant.now()
        }
    }
}