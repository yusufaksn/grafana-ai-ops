package com.grafanaaiops.aiops.chat.service.impl

import com.grafanaaiops.aiops.chat.dto.AiSystemPromptResponse
import com.grafanaaiops.aiops.chat.dto.CreateAiSystemPromptRequest
import com.grafanaaiops.aiops.chat.dto.UpdateAiSystemPromptRequest
import com.grafanaaiops.aiops.chat.model.AiSystemPromptEntity
import com.grafanaaiops.aiops.chat.repository.AiSystemPromptRepository
import com.grafanaaiops.aiops.chat.service.AiSystemPromptService
import com.grafanaaiops.aiops.common.component.SoftDeleteComponent
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Isolation
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import java.util.UUID

@Service
@Transactional(readOnly = true)
class AiSystemPromptServiceImpl(
    private val aiSystemPromptRepository: AiSystemPromptRepository,
    private val softDeleteComponent: SoftDeleteComponent
) : AiSystemPromptService {

    override fun findAll(): List<AiSystemPromptResponse> =
        aiSystemPromptRepository
            .findAllByDeletedAtIsNullOrderByNameAsc()
            .map(AiSystemPromptResponse::from)

    override fun findById(id: UUID): AiSystemPromptResponse =
        AiSystemPromptResponse.from(getEntity(id))

    override fun findDefault(): AiSystemPromptResponse =
        aiSystemPromptRepository
            .findByIsDefaultTrueAndEnabledTrueAndDeletedAtIsNull()
            ?.let(AiSystemPromptResponse::from)
            ?: throw ResponseStatusException(
                HttpStatus.SERVICE_UNAVAILABLE,
                "Default system prompt not configured"
            )

    @Transactional(isolation = Isolation.SERIALIZABLE)
    override fun create(
        request: CreateAiSystemPromptRequest
    ): AiSystemPromptResponse {

        validateName(request.name.trim())
        validateDefault(request.enabled, request.isDefault)

        if (request.isDefault) {
            clearPreviousDefault()
        }

        return AiSystemPromptResponse.from(
            savePrompt(request.toEntity())
        )
    }

    @Transactional(isolation = Isolation.SERIALIZABLE)
    override fun update(
        id: UUID,
        request: UpdateAiSystemPromptRequest
    ): AiSystemPromptResponse {

        val entity = getEntity(id)

        val name = request.name?.trim() ?: entity.name
        val enabled = request.enabled ?: entity.enabled
        val isDefault = request.isDefault ?: entity.isDefault

        validateName(name, id)
        validateDefault(enabled, isDefault)

        if (entity.isDefault && !isDefault) {
            throw ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Assign another default system prompt first"
            )
        }

        if (isDefault) {
            clearPreviousDefault(id)
        }

        return AiSystemPromptResponse.from(
            savePrompt(request.updateEntity(entity))
        )
    }

    @Transactional(isolation = Isolation.SERIALIZABLE)
    override fun delete(id: UUID) {

        val entity = getEntity(id)

        if (entity.isDefault) {
            throw ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Default system prompt cannot be deleted"
            )
        }

        entity.enabled = false

        softDeleteComponent.delete(entity)

        aiSystemPromptRepository.saveAndFlush(entity)
    }

    private fun getEntity(id: UUID): AiSystemPromptEntity =
        aiSystemPromptRepository.findByIdAndDeletedAtIsNull(id)
            ?: throw ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "System prompt not found"
            )

    private fun validateName(
        name: String,
        id: UUID? = null
    ) {
        val exists = if (id == null) {
            aiSystemPromptRepository
                .existsByNameAndDeletedAtIsNull(name)
        } else {
            aiSystemPromptRepository
                .existsByNameAndIdNotAndDeletedAtIsNull(name, id)
        }

        if (exists) {
            throw ResponseStatusException(
                HttpStatus.CONFLICT,
                "System prompt already exists"
            )
        }
    }

    private fun validateDefault(
        enabled: Boolean,
        isDefault: Boolean
    ) {
        if (isDefault && !enabled) {
            throw ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Default system prompt must be enabled"
            )
        }
    }

    private fun clearPreviousDefault(
        excludedId: UUID? = null
    ) {
        val previous = aiSystemPromptRepository
            .findByIsDefaultTrueAndDeletedAtIsNull()

        if (previous != null && previous.id != excludedId) {
            previous.isDefault = false
            aiSystemPromptRepository.saveAndFlush(previous)
        }
    }

    private fun savePrompt(
        entity: AiSystemPromptEntity
    ): AiSystemPromptEntity =
        try {
            aiSystemPromptRepository.saveAndFlush(entity)
        } catch (exception: DataIntegrityViolationException) {
            throw ResponseStatusException(
                HttpStatus.CONFLICT,
                "System prompt could not be saved",
                exception
            )
        }
}