package com.grafanaaiops.aiops.chat.repository

import com.grafanaaiops.aiops.chat.model.AiModelEntity
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository
import java.util.UUID

@Repository
interface AiModelRepository :
    JpaRepository<AiModelEntity, UUID> {

    fun findAllByDeletedAtIsNullOrderByDisplayNameAsc():
            List<AiModelEntity>

    fun findByIdAndDeletedAtIsNull(
        id: UUID
    ): AiModelEntity?

    fun findAllByProviderIdAndDeletedAtIsNull(
        providerId: UUID
    ): List<AiModelEntity>

    fun findAllByEnabledTrueAndDeletedAtIsNull():
            List<AiModelEntity>

    fun findByIsDefaultTrueAndDeletedAtIsNull():
            AiModelEntity?

    fun existsByProviderIdAndNameAndDeletedAtIsNull(
        providerId: UUID,
        name: String
    ): Boolean

    fun existsByProviderIdAndNameAndIdNotAndDeletedAtIsNull(
        providerId: UUID,
        name: String,
        id: UUID
    ): Boolean
}