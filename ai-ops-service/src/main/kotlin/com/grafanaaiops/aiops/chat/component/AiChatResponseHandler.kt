package com.grafanaaiops.aiops.chat.component

import com.grafanaaiops.aiops.chat.conversation.enum.MessageRole
import com.grafanaaiops.aiops.chat.conversation.service.AiMessageService
import com.grafanaaiops.aiops.chat.service.AiTokenUsageService
import org.slf4j.LoggerFactory
import org.springframework.ai.chat.model.ChatResponse
import org.springframework.stereotype.Component
import java.util.UUID

@Component
class AiChatResponseHandler(
    private val aiMessageService: AiMessageService,
    private val aiTokenUsageService: AiTokenUsageService
) {

    private val logger = LoggerFactory.getLogger(javaClass)

    fun completeResponse(
        userId: UUID,
        conversationId: UUID,
        modelId: UUID,
        response: ChatResponse,
        mcpServerId: UUID? = null
    ) {
        trackUsage(userId, modelId, response)

        val content = response.result?.output?.text

        if (!content.isNullOrBlank()) {
            aiMessageService.record(
                userId,
                conversationId,
                modelId,
                MessageRole.ASSISTANT,
                content,
                mcpServerId
            )
        }
    }

    private fun trackUsage(
        userId: UUID,
        modelId: UUID,
        response: ChatResponse
    ) {
        val usage = response.metadata.usage

        val inputTokens = usage.promptTokens?.toLong()
        val outputTokens = usage.completionTokens?.toLong()
        val totalTokens = usage.totalTokens?.toLong()

        if (inputTokens == null || outputTokens == null || totalTokens == null) {
            logger.warn("Token usage metadata is missing: modelId={}", modelId)
            return
        }

        aiTokenUsageService.record(
            userId = userId,
            modelId = modelId,
            inputTokens = inputTokens,
            outputTokens = outputTokens,
            totalTokens = totalTokens
        )

        logger.info(
            "Token usage: userId={}, modelId={}, input={}, output={}, total={}",
            userId,
            modelId,
            inputTokens,
            outputTokens,
            totalTokens
        )
    }

}