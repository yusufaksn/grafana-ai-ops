package com.grafanaaiops.aiops.chat.service.impl

import com.grafanaaiops.aiops.chat.dto.AiProviderResponse
import com.grafanaaiops.aiops.chat.dto.CreateAiProviderRequest
import com.grafanaaiops.aiops.chat.dto.UpdateAiProviderRequest
import com.grafanaaiops.aiops.chat.model.AiProviderEntity
import com.grafanaaiops.aiops.chat.repository.AiProviderRepository
import com.grafanaaiops.aiops.chat.service.AiProviderService
import com.grafanaaiops.aiops.common.component.SoftDeleteComponent
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import java.util.UUID

@Service
@Transactional(readOnly = true)
class AiProviderServiceImpl(
    private val aiProviderRepository: AiProviderRepository,
    private val softDeleteComponent: SoftDeleteComponent
) : AiProviderService {

    override fun findAll(): List<AiProviderResponse> {
        return aiProviderRepository
            .findAllByDeletedAtIsNullOrderByNameAsc()
            .map(AiProviderResponse::from)
    }

    override fun findById(id: UUID): AiProviderResponse {
        return AiProviderResponse.from(getEntity(id))
    }

    @Transactional
    override fun create(
        request: CreateAiProviderRequest
    ): AiProviderResponse {

        val code = request.code.trim().lowercase()

        if (aiProviderRepository.existsByCodeAndDeletedAtIsNull(code)) {
            throw ResponseStatusException(
                HttpStatus.CONFLICT,
                "AI provider already exists"
            )
        }

        val entity = request.copy(
            name = request.name.trim(),
            code = code
        ).toEntity()

        return AiProviderResponse.from(saveProvider(entity))
    }

    @Transactional
    override fun update(
        id: UUID,
        request: UpdateAiProviderRequest
    ): AiProviderResponse {

        val entity = getEntity(id)
        val code = request.code?.trim()?.lowercase()

        if (
            code != null &&
            aiProviderRepository
                .existsByCodeAndIdNotAndDeletedAtIsNull(code, id)
        ) {
            throw ResponseStatusException(
                HttpStatus.CONFLICT,
                "AI provider already exists"
            )
        }

        val updatedEntity = request.copy(
            name = request.name?.trim(),
            code = code
        ).updateEntity(entity)

        return AiProviderResponse.from(saveProvider(updatedEntity))
    }

    @Transactional
    override fun delete(id: UUID) {
        val entity = getEntity(id)

        entity.enabled = false

        softDeleteComponent.delete(entity)

        aiProviderRepository.saveAndFlush(entity)
    }

    private fun getEntity(id: UUID): AiProviderEntity {
        return aiProviderRepository
            .findByIdAndDeletedAtIsNull(id)
            ?: throw ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "AI provider not found"
            )
    }

    private fun saveProvider(
        entity: AiProviderEntity
    ): AiProviderEntity {
        return try {
            aiProviderRepository.saveAndFlush(entity)
        } catch (exception: DataIntegrityViolationException) {
            throw ResponseStatusException(
                HttpStatus.CONFLICT,
                "AI provider could not be saved",
                exception
            )
        }
    }
}