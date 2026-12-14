package com.grafanaaiops.aiops.chat.component

import com.grafanaaiops.aiops.chat.factory.AiChatModelFactory
import com.grafanaaiops.aiops.chat.repository.AiModelRepository
import com.grafanaaiops.aiops.chat.repository.AiProviderRepository
import io.micrometer.observation.ObservationRegistry
import org.springframework.ai.chat.client.ChatClient
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Component
import org.springframework.web.server.ResponseStatusException
import java.util.UUID

@Component
class AiChatClientProvider(
    private val aiChatModelFactory: AiChatModelFactory,
    private val aiModelRepository: AiModelRepository,
    private val aiProviderRepository: AiProviderRepository,
    private val observationRegistry: ObservationRegistry
) {

    fun getChatClient(modelId: UUID): ChatClient {
        val model = aiModelRepository.findByIdAndDeletedAtIsNull(modelId)
            ?: throw ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Model not found"
            )

        val provider = aiProviderRepository
            .findByIdAndDeletedAtIsNull(model.providerId)
            ?: throw ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Provider not found"
            )

        if (!model.enabled || !provider.enabled) {
            throw ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Model or provider is disabled"
            )
        }

        return ChatClient.builder(
            aiChatModelFactory.create(provider, model.name),
            observationRegistry,
            null,
            null,
            null
        ).build()
    }
}