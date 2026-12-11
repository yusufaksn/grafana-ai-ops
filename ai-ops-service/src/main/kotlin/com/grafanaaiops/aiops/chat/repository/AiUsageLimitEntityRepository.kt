package com.grafanaaiops.aiops.chat.repository

import com.grafanaaiops.aiops.chat.enum.UsagePeriodType
import com.grafanaaiops.aiops.chat.model.AiUsageLimitEntity
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository
import java.util.UUID

@Repository
interface AiUsageLimitEntityRepository :
    JpaRepository<AiUsageLimitEntity, UUID> {

    fun findByIdAndDeletedAtIsNull(
        id: UUID
    ): AiUsageLimitEntity?

    fun findAllByDeletedAtIsNull(): List<AiUsageLimitEntity>

    fun findAllByUserIdAndDeletedAtIsNull(
        userId: UUID
    ): List<AiUsageLimitEntity>

    fun findAllByModelIdAndDeletedAtIsNull(
        modelId: UUID
    ): List<AiUsageLimitEntity>

    fun findAllByUserIdAndModelIdAndDeletedAtIsNull(
        userId: UUID,
        modelId: UUID
    ): List<AiUsageLimitEntity>

    fun findByUserIdAndModelIdAndPeriodTypeAndDeletedAtIsNull(
        userId: UUID,
        modelId: UUID,
        periodType: UsagePeriodType
    ): AiUsageLimitEntity?

    fun existsByUserIdAndModelIdAndPeriodTypeAndDeletedAtIsNull(
        userId: UUID,
        modelId: UUID,
        periodType: UsagePeriodType
    ): Boolean
}