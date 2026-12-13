package com.grafanaaiops.aiops.chat.repository

import com.grafanaaiops.aiops.chat.dto.AiTokenUsageReportProjection
import com.grafanaaiops.aiops.chat.dto.AiUsageLimitProjection
import com.grafanaaiops.aiops.chat.model.AiTokenUsageEntity
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.time.Instant
import java.util.UUID

interface AiTokenUsageRepository : JpaRepository<AiTokenUsageEntity, UUID> {

    @Query(
        value = """
            WITH usage_totals AS (
                SELECT
                    COALESCE(SUM(total_tokens) FILTER (
                        WHERE created_at >= :dayStart
                          AND created_at < :dayEnd
                    ), 0) AS daily_tokens,
                    COALESCE(SUM(total_tokens), 0) AS monthly_tokens
                FROM ai_token_usages
                WHERE user_id = :userId
                  AND model_id = :modelId
                  AND created_at >= :monthStart
                  AND created_at < :monthEnd
                  AND deleted_at IS NULL
            )
            SELECT
                COUNT(l.id) > 0 AS "limitDefined",
                COALESCE(BOOL_OR(
                    l.period_type = 'DAILY'
                    AND u.daily_tokens >= l.token_limit
                ), FALSE) AS "dailyExceeded",
                COALESCE(BOOL_OR(
                    l.period_type = 'MONTHLY'
                    AND u.monthly_tokens >= l.token_limit
                ), FALSE) AS "monthlyExceeded"
            FROM ai_usage_limits l
            CROSS JOIN usage_totals u
            WHERE l.user_id = :userId
              AND l.model_id = :modelId
              AND l.deleted_at IS NULL
        """,
        nativeQuery = true
    )
    fun findLimitStatus(
        @Param("userId") userId: UUID,
        @Param("modelId") modelId: UUID,
        @Param("dayStart") dayStart: Instant,
        @Param("dayEnd") dayEnd: Instant,
        @Param("monthStart") monthStart: Instant,
        @Param("monthEnd") monthEnd: Instant
    ): AiUsageLimitProjection

    @Query(
        value = """
        SELECT
            CAST(t.created_at AT TIME ZONE 'Europe/Istanbul' AS DATE) AS "usageDate",
            u.id AS "userId",
            u.username AS "username",
            p.name AS "providerName",
            m.display_name AS "modelName",
            CAST(SUM(t.input_tokens) AS BIGINT) AS "inputTokens",
            CAST(SUM(t.output_tokens) AS BIGINT) AS "outputTokens",
            CAST(SUM(t.total_tokens) AS BIGINT) AS "totalTokens"
        FROM ai_token_usages t
        JOIN users u ON u.id = t.user_id
        JOIN ai_models m ON m.id = t.model_id
        JOIN ai_providers p ON p.id = m.provider_id
        WHERE t.created_at >= :startDate
          AND t.created_at < :endDate
          AND t.deleted_at IS NULL
        GROUP BY
            "usageDate",
            u.id,
            u.username,
            p.id,
            p.name,
            m.id,
            m.display_name
        ORDER BY "usageDate" DESC, "totalTokens" DESC
    """,
        nativeQuery = true
    )
    fun findUsageReport(
        @Param("startDate") startDate: Instant,
        @Param("endDate") endDate: Instant
    ): List<AiTokenUsageReportProjection>
}