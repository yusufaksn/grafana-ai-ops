package com.grafanaaiops.aiops.chat.repository

import com.grafanaaiops.aiops.chat.model.AiProviderEntity
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository
import java.util.UUID

@Repository
interface AiProviderRepository :
    JpaRepository<AiProviderEntity, UUID> {

    fun findAllByDeletedAtIsNullOrderByNameAsc():
            List<AiProviderEntity>

    fun findByIdAndDeletedAtIsNull(
        id: UUID
    ): AiProviderEntity?

    fun existsByCodeAndDeletedAtIsNull(
        code: String
    ): Boolean

    fun existsByCodeAndIdNotAndDeletedAtIsNull(
        code: String,
        id: UUID
    ): Boolean
}