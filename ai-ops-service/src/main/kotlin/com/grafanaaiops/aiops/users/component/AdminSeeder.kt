package com.grafanaaiops.aiops.users.component

import com.grafanaaiops.aiops.users.dto.CreateUserRequest
import com.grafanaaiops.aiops.users.enum.UserRole
import com.grafanaaiops.aiops.users.repository.UserRepository
import com.grafanaaiops.aiops.users.service.UserService
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.stereotype.Component

@Component
class AdminSeeder(
    private val userRepository: UserRepository,
    private val userService: UserService,

    @Value("\${ADMIN_SEED_ENABLED:false}")
    private val enabled: Boolean,

    @Value("\${ADMIN_USERNAME:admin}")
    private val username: String,

    @Value("\${ADMIN_EMAIL:}")
    private val email: String,

    @Value("\${ADMIN_PASSWORD:}")
    private val password: String

) : ApplicationRunner {

    override fun run(args: ApplicationArguments) {

        if (!enabled) return

        if (userRepository.existsByRoleAndEnabledTrueAndDeletedAtIsNull(
                UserRole.ADMIN
            )
        ) return

        require(username.isNotBlank())
        require(email.isNotBlank())
        require(password.isNotBlank() && password.length >= 12) {
            "Admin password must contain at least 12 characters"
        }

        userService.saveUser(
            CreateUserRequest(
                username = username,
                email = email,
                password = password,
                firstName = "System",
                lastName = "Admin",
                role = UserRole.ADMIN,
                enabled = true
            )
        )
    }
}