package com.grafanaaiops.aiops.chat.service.impl

import com.grafanaaiops.aiops.chat.dto.AiModelResponse
import com.grafanaaiops.aiops.chat.dto.CreateAiModelRequest
import com.grafanaaiops.aiops.chat.dto.UpdateAiModelRequest
import com.grafanaaiops.aiops.chat.model.AiModelEntity
import com.grafanaaiops.aiops.chat.repository.AiModelRepository
import com.grafanaaiops.aiops.chat.repository.AiProviderRepository
import com.grafanaaiops.aiops.chat.service.AiModelService
import com.grafanaaiops.aiops.common.component.SoftDeleteComponent
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import java.util.UUID

@Service
@Transactional(readOnly = true)
class AiModelServiceImpl(
    private val aiModelRepository: AiModelRepository,
    private val aiProviderRepository: AiProviderRepository,
    private val softDeleteComponent: SoftDeleteComponent
) : AiModelService {

    override fun findAll(): List<AiModelResponse> =
        aiModelRepository
            .findAllByDeletedAtIsNullOrderByDisplayNameAsc()
            .map(AiModelResponse::from)

    override fun findById(id: UUID): AiModelResponse =
        AiModelResponse.from(getEntity(id))

    @Transactional
    override fun create(request: CreateAiModelRequest): AiModelResponse {
        validateModel(
            providerId = request.providerId,
            name = request.name,
            enabled = request.enabled,
            isDefault = request.isDefault
        )

        return AiModelResponse.from(
            saveModel(request.toEntity())
        )
    }

    @Transactional
    override fun update(
        id: UUID,
        request: UpdateAiModelRequest
    ): AiModelResponse {
        val entity = getEntity(id)

        validateModel(
            providerId = request.providerId ?: entity.providerId,
            name = request.name ?: entity.name,
            enabled = request.enabled ?: entity.enabled,
            isDefault = request.isDefault ?: entity.isDefault,
            id = id
        )

        return AiModelResponse.from(
            saveModel(request.updateEntity(entity))
        )
    }

    @Transactional
    override fun delete(id: UUID) {
        val entity = getEntity(id)

        entity.enabled = false
        entity.isDefault = false

        softDeleteComponent.delete(entity)

        aiModelRepository.saveAndFlush(entity)
    }

    private fun getEntity(id: UUID): AiModelEntity =
        aiModelRepository.findByIdAndDeletedAtIsNull(id)
            ?: throw ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "AI model not found"
            )

    private fun validateModel(
        providerId: UUID,
        name: String,
        enabled: Boolean,
        isDefault: Boolean,
        id: UUID? = null
    ) {
        val provider = aiProviderRepository
            .findByIdAndDeletedAtIsNull(providerId)
            ?: throw ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "AI provider not found"
            )

        val exists = if (id == null) {
            aiModelRepository
                .existsByProviderIdAndNameAndDeletedAtIsNull(
                    providerId, name
                )
        } else {
            aiModelRepository
                .existsByProviderIdAndNameAndIdNotAndDeletedAtIsNull(
                    providerId, name, id
                )
        }

        if (exists) {
            throw ResponseStatusException(
                HttpStatus.CONFLICT,
                "AI model already exists"
            )
        }

        if (isDefault) {
            if (!enabled || !provider.enabled) {
                throw ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Default model and its provider must be enabled"
                )
            }

            val defaultModel = aiModelRepository
                .findByIsDefaultTrueAndDeletedAtIsNull()

            if (defaultModel != null && defaultModel.id != id) {
                throw ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Default AI model already exists"
                )
            }
        }
    }

    private fun saveModel(entity: AiModelEntity): AiModelEntity =
        try {
            aiModelRepository.saveAndFlush(entity)
        } catch (exception: DataIntegrityViolationException) {
            throw ResponseStatusException(
                HttpStatus.CONFLICT,
                "AI model could not be saved",
                exception
            )
        }
}