package com.grafanaaiops.aiops.chat.conversation.repository

import com.grafanaaiops.aiops.chat.conversation.model.AiConversationEntity
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface AiConversationRepository :
    JpaRepository<AiConversationEntity, UUID> {

    fun findByIdAndUserIdAndDeletedAtIsNull(
        id: UUID,
        userId: UUID
    ): AiConversationEntity?

    @Query("""
        SELECT c
        FROM AiConversationEntity c
        WHERE c.userId = :userId
          AND c.deletedAt IS NULL
        ORDER BY COALESCE(c.updatedAt, c.createdAt) DESC
    """)
    fun findAllByUserId(
        @Param("userId") userId: UUID
    ): List<AiConversationEntity>
}