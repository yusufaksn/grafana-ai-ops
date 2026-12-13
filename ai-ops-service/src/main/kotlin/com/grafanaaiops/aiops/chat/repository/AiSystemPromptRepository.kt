package com.grafanaaiops.aiops.chat.repository

import com.grafanaaiops.aiops.chat.model.AiSystemPromptEntity
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface AiSystemPromptRepository :
    JpaRepository<AiSystemPromptEntity, UUID> {

    fun findAllByDeletedAtIsNullOrderByNameAsc():
            List<AiSystemPromptEntity>

    fun findByIdAndDeletedAtIsNull(
        id: UUID
    ): AiSystemPromptEntity?

    fun findByIsDefaultTrueAndDeletedAtIsNull():
            AiSystemPromptEntity?

    fun findByIsDefaultTrueAndEnabledTrueAndDeletedAtIsNull():
            AiSystemPromptEntity?

    fun existsByNameAndDeletedAtIsNull(
        name: String
    ): Boolean

    fun existsByNameAndIdNotAndDeletedAtIsNull(
        name: String,
        id: UUID
    ): Boolean
}