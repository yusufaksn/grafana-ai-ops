package com.grafanaaiops.aiops.users.repository

import com.grafanaaiops.aiops.users.enum.UserRole
import com.grafanaaiops.aiops.users.model.UserEntity
import jakarta.persistence.LockModeType
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface UserRepository : JpaRepository<UserEntity, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    fun findByIdAndDeletedAtIsNull(id: UUID): UserEntity?

    fun findByUsernameAndDeletedAtIsNull(username: String): UserEntity?

    fun findByEmailAndDeletedAtIsNull(email: String): UserEntity?

    fun findAllByDeletedAtIsNull(): List<UserEntity>

    fun existsByUsername(username: String): Boolean

    fun existsByEmail(email: String): Boolean

    fun existsByUsernameAndIdNot(username: String, id: UUID): Boolean

    fun existsByEmailAndIdNot(email: String, id: UUID): Boolean

    fun existsByRoleAndEnabledTrueAndDeletedAtIsNull(
        role: UserRole
    ): Boolean

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query(
        """
        SELECT u FROM UserEntity u
        WHERE u.role = :role
          AND u.enabled = true
          AND u.deletedAt IS NULL
        ORDER BY u.id
        """
    )
    fun findActiveUsersByRoleForUpdate(
        @Param("role") role: UserRole
    ): List<UserEntity>
}