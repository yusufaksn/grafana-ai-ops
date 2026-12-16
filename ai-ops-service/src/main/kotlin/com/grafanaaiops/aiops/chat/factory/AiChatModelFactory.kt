
package com.grafanaaiops.aiops.chat.factory

import com.grafanaaiops.aiops.chat.model.AiProviderEntity
import com.google.genai.Client
import org.springframework.ai.anthropic.AnthropicChatModel
import org.springframework.ai.anthropic.AnthropicChatOptions
import org.springframework.ai.chat.model.ChatModel
import org.springframework.ai.google.genai.GoogleGenAiChatModel
import org.springframework.ai.google.genai.GoogleGenAiChatOptions
import org.springframework.ai.ollama.OllamaChatModel
import org.springframework.ai.ollama.api.OllamaApi
import org.springframework.ai.ollama.api.OllamaChatOptions
import org.springframework.ai.openai.OpenAiChatModel
import org.springframework.ai.openai.OpenAiChatOptions
import org.springframework.core.env.Environment
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import org.springframework.web.reactive.function.client.WebClient

@Component
class AiChatModelFactory(
    private val environment: Environment,
    private val restClientBuilder: RestClient.Builder,
    private val webClientBuilder: WebClient.Builder
) {

    fun create(provider: AiProviderEntity, modelName: String): ChatModel {
        return when (provider.code) {
            "ollama" -> createOllama(provider, modelName)
            "openai" -> createOpenAi(provider, modelName)
            "anthropic" -> createAnthropic(provider, modelName)
            "google-genai" -> createGemini(provider, modelName)
            else -> error("Unsupported provider: ${provider.code}")
        }
    }

    private fun createOllama(
        provider: AiProviderEntity,
        modelName: String
    ): ChatModel {
        val api = OllamaApi.builder()
            .baseUrl(resolve(provider.baseUrlRef, "spring.ai.ollama.base-url"))
            .restClientBuilder(restClientBuilder.clone())
            .webClientBuilder(webClientBuilder.clone())
            .build()

        val numCtx = environment.getRequiredProperty(
            "spring.ai.ollama.chat.num-ctx",
            Int::class.javaObjectType
        )

        return OllamaChatModel.builder()
            .ollamaApi(api)
            .options(
                OllamaChatOptions.builder()
                    .model(modelName)
                    .numCtx(numCtx)
                    .build()
            )
            .build()
    }

    private fun createOpenAi(
        provider: AiProviderEntity,
        modelName: String
    ): ChatModel {
        return OpenAiChatModel.builder()
            .options(
                OpenAiChatOptions.builder()
                    .apiKey(resolve(provider.apiKeyRef, "spring.ai.openai.api-key"))
                    .model(modelName)
                    .build()
            )
            .build()
    }

    private fun createAnthropic(
        provider: AiProviderEntity,
        modelName: String
    ): ChatModel {
        return AnthropicChatModel.builder()
            .options(
                AnthropicChatOptions.builder()
                    .apiKey(resolve(provider.apiKeyRef, "spring.ai.anthropic.api-key"))
                    .model(modelName)
                    .build()
            )
            .build()
    }

    private fun createGemini(
        provider: AiProviderEntity,
        modelName: String
    ): ChatModel {
        val client = Client.builder()
            .apiKey(resolve(provider.apiKeyRef, "spring.ai.google.genai.api-key"))
            .build()

        return GoogleGenAiChatModel.builder()
            .genAiClient(client)
            .options(
                GoogleGenAiChatOptions.builder()
                    .model(modelName)
                    .build()
            )
            .build()
    }

    private fun resolve(ref: String?, expectedRef: String): String {
        require(ref == expectedRef) {
            "Invalid configuration reference"
        }

        return environment.getRequiredProperty(expectedRef)
            .also {
                require(it.isNotBlank()) {
                    "Missing configuration: $expectedRef"
                }
            }
    }
}
