package com.grafanaaiops.aiops.chat.dto

import com.grafanaaiops.aiops.chat.enum.UsagePeriodType
import com.grafanaaiops.aiops.chat.model.AiUsageLimitEntity
import jakarta.validation.constraints.PositiveOrZero
import java.time.Instant
import java.util.UUID

data class AiUsageLimitResponse(
    val id: UUID,
    val userId: UUID,
    val modelId: UUID,
    val periodType: UsagePeriodType,
    val tokenLimit: Long,
    val createdAt: Instant?,
    val createdBy: UUID?,
    val updatedAt: Instant?,
    val updatedBy: UUID?,
    val deletedAt: Instant?,
    val deletedBy: UUID?
) {
    companion object {
        fun from(entity: AiUsageLimitEntity) =
            AiUsageLimitResponse(
                id = requireNotNull(entity.id),
                userId = entity.userId,
                modelId = entity.modelId,
                periodType = entity.periodType,
                tokenLimit = entity.tokenLimit,
                createdAt = entity.createdAt,
                createdBy = entity.createdBy,
                updatedAt = entity.updatedAt,
                updatedBy = entity.updatedBy,
                deletedAt = entity.deletedAt,
                deletedBy = entity.deletedBy
            )
    }
}

data class CreateAiUsageLimitRequest(

    val userId: UUID,

    val modelId: UUID,

    val periodType: UsagePeriodType,

    @field:PositiveOrZero
    val tokenLimit: Long

) {
    fun toEntity() = AiUsageLimitEntity(
        userId = userId,
        modelId = modelId,
        periodType = periodType,
        tokenLimit = tokenLimit
    )
}

data class UpdateAiUsageLimitRequest(

    @field:PositiveOrZero
    val tokenLimit: Long

) {
    fun updateEntity(
        entity: AiUsageLimitEntity
    ): AiUsageLimitEntity {
        entity.tokenLimit = tokenLimit

        return entity
    }
}