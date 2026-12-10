package com.grafanaaiops.aiops.users.security

import com.grafanaaiops.aiops.users.repository.UserRepository
import org.springframework.security.core.userdetails.User
import org.springframework.security.core.userdetails.UserDetails
import org.springframework.security.core.userdetails.UserDetailsService
import org.springframework.security.core.userdetails.UsernameNotFoundException
import org.springframework.stereotype.Service

@Service
class CustomUserDetailsService(
    private val userRepository: UserRepository
) : UserDetailsService {

    override fun loadUserByUsername(username: String): UserDetails {
        val user = userRepository.findByUsernameAndDeletedAtIsNull(username)
            ?: throw UsernameNotFoundException("User not found")

        return User.withUsername(user.username)
            .password(user.password)
            .roles(user.role.name)
            .disabled(!user.enabled)
            .build()
    }
}
