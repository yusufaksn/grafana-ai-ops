package com.grafanaaiops.aiops.chat.service.impl

import com.grafanaaiops.aiops.chat.model.AiTokenUsageEntity
import com.grafanaaiops.aiops.chat.repository.AiTokenUsageRepository
import com.grafanaaiops.aiops.chat.service.AiTokenUsageService
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID
import com.grafanaaiops.aiops.chat.dto.AiTokenUsageReportProjection
import java.time.Instant

@Service
class AiTokenUsageServiceImpl(
    private val aiTokenUsageRepository: AiTokenUsageRepository
) : AiTokenUsageService {

    @Transactional
    override fun record(
        userId: UUID,
        modelId: UUID,
        inputTokens: Long,
        outputTokens: Long,
        totalTokens: Long
    ) {
        aiTokenUsageRepository.save(
            AiTokenUsageEntity(
                userId = userId,
                modelId = modelId,
                inputTokens = inputTokens,
                outputTokens = outputTokens,
                totalTokens = totalTokens
            )
        )
    }

    @Transactional(readOnly = true)
    override fun checkLimit(userId: UUID, modelId: UUID) {
        val today = LocalDate.now(ZoneOffset.UTC)
        val firstDayOfMonth = today.withDayOfMonth(1)

        val dayStart = today.atStartOfDay().toInstant(ZoneOffset.UTC)
        val dayEnd = today.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC)

        val monthStart = firstDayOfMonth.atStartOfDay().toInstant(ZoneOffset.UTC)
        val monthEnd = firstDayOfMonth.plusMonths(1)
            .atStartOfDay().toInstant(ZoneOffset.UTC)

        val status = aiTokenUsageRepository.findLimitStatus(
            userId,
            modelId,
            dayStart,
            dayEnd,
            monthStart,
            monthEnd
        )

        if (status.monthlyExceeded) {
            throw ResponseStatusException(
                HttpStatus.TOO_MANY_REQUESTS,
                "Monthly token limit reached. Retry at $monthEnd"
            )
        }

        if (status.dailyExceeded) {
            throw ResponseStatusException(
                HttpStatus.TOO_MANY_REQUESTS,
                "Daily token limit reached. Retry at $dayEnd"
            )
        }

        if (!status.limitDefined) {
            throw ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Token usage limit is not configured"
            )
        }
    }

    @Transactional(readOnly = true)
    override fun findUsageReport(
        startDate: Instant,
        endDate: Instant
    ): List<AiTokenUsageReportProjection> {

        if (!startDate.isBefore(endDate)) {
            throw ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid date range"
            )
        }

        return aiTokenUsageRepository.findUsageReport(
            startDate,
            endDate
        )
    }
}