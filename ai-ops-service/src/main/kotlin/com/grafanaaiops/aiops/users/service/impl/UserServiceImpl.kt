package com.grafanaaiops.aiops.users.service.impl

import com.grafanaaiops.aiops.common.component.SoftDeleteComponent
import com.grafanaaiops.aiops.users.dto.CreateUserRequest
import com.grafanaaiops.aiops.users.dto.UpdateUserRequest
import com.grafanaaiops.aiops.users.dto.UserResponse
import com.grafanaaiops.aiops.users.model.UserEntity
import com.grafanaaiops.aiops.users.enum.UserRole
import com.grafanaaiops.aiops.users.repository.UserRepository
import com.grafanaaiops.aiops.users.service.UserService
import org.springframework.http.HttpStatus
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import java.util.UUID

@Service
class UserServiceImpl(
    private val userRepository: UserRepository,
    private val passwordEncoder: PasswordEncoder,
    private val softDeleteComponent: SoftDeleteComponent
) : UserService {

    @Transactional
    override fun saveUser(request: CreateUserRequest): UserResponse {

        if (userRepository.existsByUsername(request.username)) {
            throw ResponseStatusException(
                HttpStatus.CONFLICT,
                "Username already in use"
            )
        }

        if (userRepository.existsByEmail(request.email)) {
            throw ResponseStatusException(
                HttpStatus.CONFLICT,
                "Email already in use"
            )
        }

        val entity = request.toEntity(
            encodedPassword = encodePassword(request.password)
        )

        return UserResponse.from(userRepository.saveAndFlush(entity))
    }

    @Transactional
    override fun updateUser(
        id: UUID,
        request: UpdateUserRequest
    ): UserResponse {

        val activeAdmins = userRepository
            .findActiveUsersByRoleForUpdate(UserRole.ADMIN)

        val user = userRepository.findByIdAndDeletedAtIsNull(id)
            ?: throw ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "User not found: $id"
            )

        val newUsername = request.username

        if (newUsername != null && newUsername != user.username &&
            userRepository.existsByUsernameAndIdNot(newUsername, id)
        ) {
            throw ResponseStatusException(
                HttpStatus.CONFLICT,
                "Username already in use"
            )
        }

        val newEmail = request.email

        if (newEmail != null && newEmail != user.email &&
            userRepository.existsByEmailAndIdNot(newEmail, id)
        ) {
            throw ResponseStatusException(
                HttpStatus.CONFLICT,
                "Email already in use"
            )
        }

        if (request.role == UserRole.USER || request.enabled == false) {
            validateAdminRemoval(user, activeAdmins.size)
        }

        val encodedPassword = request.password?.let {
            encodePassword(it)
        }

        val updatedEntity = request.updateEntity(
            entity = user,
            encodedPassword = encodedPassword
        )

        return UserResponse.from(
            userRepository.saveAndFlush(updatedEntity)
        )
    }

    @Transactional(readOnly = true)
    override fun findAll(): List<UserResponse> {
        return userRepository.findAllByDeletedAtIsNull()
            .map(UserResponse::from)
    }

    @Transactional
    override fun deleteById(id: UUID) {

        val activeAdmins = userRepository
            .findActiveUsersByRoleForUpdate(UserRole.ADMIN)

        val user = userRepository.findByIdAndDeletedAtIsNull(id)
            ?: throw ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "User not found: $id"
            )

        validateAdminRemoval(user, activeAdmins.size)

        user.enabled = false
        softDeleteComponent.delete(user)
    }

    private fun validateAdminRemoval(
        user: UserEntity,
        activeAdminCount: Int
    ) {
        if (user.role == UserRole.ADMIN &&
            user.enabled &&
            activeAdminCount <= 1
        ) {
            throw ResponseStatusException(
                HttpStatus.CONFLICT,
                "The last active admin cannot be removed or disabled"
            )
        }
    }

    private fun encodePassword(password: String): String {

        if (password.toByteArray(Charsets.UTF_8).size > 72) {
            throw ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Password must not exceed 72 bytes"
            )
        }

        return checkNotNull(passwordEncoder.encode(password))
    }
}