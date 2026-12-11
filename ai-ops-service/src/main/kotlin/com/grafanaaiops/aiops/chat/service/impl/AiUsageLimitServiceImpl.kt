package com.grafanaaiops.aiops.chat.service.impl

import com.grafanaaiops.aiops.chat.dto.AiUsageLimitResponse
import com.grafanaaiops.aiops.chat.dto.CreateAiUsageLimitRequest
import com.grafanaaiops.aiops.chat.dto.UpdateAiUsageLimitRequest
import com.grafanaaiops.aiops.chat.model.AiUsageLimitEntity
import com.grafanaaiops.aiops.chat.repository.AiModelRepository
import com.grafanaaiops.aiops.chat.repository.AiUsageLimitEntityRepository
import com.grafanaaiops.aiops.chat.service.AiUsageLimitService
import com.grafanaaiops.aiops.common.component.SoftDeleteComponent
import com.grafanaaiops.aiops.users.repository.UserRepository
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import java.util.UUID

@Service
class AiUsageLimitServiceImpl(
    private val aiUsageLimitEntityRepository: AiUsageLimitEntityRepository,
    private val aiModelRepository: AiModelRepository,
    private val userRepository: UserRepository,
    private val softDeleteComponent: SoftDeleteComponent
) : AiUsageLimitService {

    @Transactional
    override fun save(
        request: CreateAiUsageLimitRequest
    ): AiUsageLimitResponse {

        if (userRepository.findByIdAndDeletedAtIsNull(request.userId) == null) {
            throw ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "User not found: ${request.userId}"
            )
        }

        if (aiModelRepository.findByIdAndDeletedAtIsNull(request.modelId) == null) {
            throw ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "AI model not found: ${request.modelId}"
            )
        }

        if (
            aiUsageLimitEntityRepository
                .existsByUserIdAndModelIdAndPeriodTypeAndDeletedAtIsNull(
                    request.userId,
                    request.modelId,
                    request.periodType
                )
        ) {
            throw ResponseStatusException(
                HttpStatus.CONFLICT,
                "Usage limit already exists for this user, model and period"
            )
        }

        return AiUsageLimitResponse.from(
            aiUsageLimitEntityRepository.saveAndFlush(
                request.toEntity()
            )
        )
    }

    @Transactional
    override fun update(
        id: UUID,
        request: UpdateAiUsageLimitRequest
    ): AiUsageLimitResponse {

        val entity = findEntityById(id)

        return AiUsageLimitResponse.from(
            aiUsageLimitEntityRepository.saveAndFlush(
                request.updateEntity(entity)
            )
        )
    }

    @Transactional(readOnly = true)
    override fun findById(id: UUID): AiUsageLimitResponse {
        return AiUsageLimitResponse.from(findEntityById(id))
    }

    @Transactional(readOnly = true)
    override fun findAll(): List<AiUsageLimitResponse> {
        return aiUsageLimitEntityRepository
            .findAllByDeletedAtIsNull()
            .map(AiUsageLimitResponse::from)
    }

    @Transactional(readOnly = true)
    override fun findAllByUserId(
        userId: UUID
    ): List<AiUsageLimitResponse> {
        return aiUsageLimitEntityRepository
            .findAllByUserIdAndDeletedAtIsNull(userId)
            .map(AiUsageLimitResponse::from)
    }

    @Transactional(readOnly = true)
    override fun findAllByModelId(
        modelId: UUID
    ): List<AiUsageLimitResponse> {
        return aiUsageLimitEntityRepository
            .findAllByModelIdAndDeletedAtIsNull(modelId)
            .map(AiUsageLimitResponse::from)
    }

    @Transactional
    override fun deleteById(id: UUID) {
        softDeleteComponent.delete(findEntityById(id))
    }

    private fun findEntityById(id: UUID): AiUsageLimitEntity {
        return aiUsageLimitEntityRepository
            .findByIdAndDeletedAtIsNull(id)
            ?: throw ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "AI usage limit not found: $id"
            )
    }
}