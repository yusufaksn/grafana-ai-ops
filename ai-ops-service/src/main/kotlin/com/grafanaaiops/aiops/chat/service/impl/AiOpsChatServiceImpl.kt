package com.grafanaaiops.aiops.chat.service.impl

import com.grafanaaiops.aiops.chat.component.AiChatClientProvider
import com.grafanaaiops.aiops.chat.component.AiChatResponseHandler
import com.grafanaaiops.aiops.chat.component.AiConversationHistoryProvider
import com.grafanaaiops.aiops.chat.conversation.dto.CreateAiConversationRequest
import com.grafanaaiops.aiops.chat.conversation.enum.MessageRole
import com.grafanaaiops.aiops.chat.conversation.service.AiConversationService
import com.grafanaaiops.aiops.chat.conversation.service.AiMessageService
import com.grafanaaiops.aiops.chat.dto.AiChatResult
import com.grafanaaiops.aiops.chat.dto.AiChatStreamResult
import com.grafanaaiops.aiops.chat.service.AiOpsChatService
import com.grafanaaiops.aiops.chat.service.AiSystemPromptService
import com.grafanaaiops.aiops.chat.service.AiTokenUsageService
import com.grafanaaiops.aiops.chat.service.McpChatToolService
import com.grafanaaiops.aiops.common.component.CurrentUserIdProvider
import org.springframework.ai.chat.model.MessageAggregator
import org.springframework.security.concurrent.DelegatingSecurityContextRunnable
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.stereotype.Service
import reactor.core.scheduler.Schedulers
import java.util.UUID

@Service
class AiOpsChatServiceImpl(
    private val mcpTools: McpChatToolService,
    private val aiTokenUsageService: AiTokenUsageService,
    private val currentUserIdProvider: CurrentUserIdProvider,
    private val aiConversationService: AiConversationService,
    private val aiMessageService: AiMessageService,
    private val aiSystemPromptService: AiSystemPromptService,
    private val aiConversationHistoryProvider: AiConversationHistoryProvider,
    private val aiChatResponseHandler: AiChatResponseHandler,
    private val aiChatClientProvider: AiChatClientProvider
) : AiOpsChatService {

    private val systemPrompt: String
        get() = aiSystemPromptService.findDefault().content

    override fun chat(
        modelId: UUID,
        message: String,
        conversationId: UUID?,
        mcpServerId: UUID?
    ): AiChatResult {

        val userId = currentUserIdProvider.getCurrentUserId()
        val chatClient = aiChatClientProvider.getChatClient(modelId)

        aiTokenUsageService.checkLimit(userId, modelId)

        val tools = mcpTools.select(mcpServerId)
        val currentConversationId = resolveConversation(conversationId, message, mcpServerId)
        val history = aiConversationHistoryProvider.getHistory(userId, currentConversationId, mcpServerId)

        aiMessageService.record(
            userId,
            currentConversationId,
            modelId,
            MessageRole.USER,
            message,
            mcpServerId
        )

        val response = chatClient.prompt()
            .system(systemPrompt)
            .messages(history)
            .user(message)
            .tools(*tools)
            .call()
            .chatResponse()

        response?.let {
            aiChatResponseHandler.completeResponse(
                userId,
                currentConversationId,
                modelId,
                it,
                mcpServerId
            )
        }

        return AiChatResult(
            conversationId = currentConversationId,
            response = response?.result?.output?.text
                ?: "Unable to generate an analysis result."
        )
    }

    override fun stream(
        modelId: UUID,
        message: String,
        conversationId: UUID?,
        mcpServerId: UUID?
    ): AiChatStreamResult {

        val userId = currentUserIdProvider.getCurrentUserId()

        val securityContext = SecurityContextHolder.createEmptyContext()
        securityContext.authentication =
            SecurityContextHolder.getContext().authentication

        val chatClient = aiChatClientProvider.getChatClient(modelId)

        aiTokenUsageService.checkLimit(userId, modelId)

        val tools = mcpTools.select(mcpServerId)
        val currentConversationId = resolveConversation(conversationId, message, mcpServerId)
        val history = aiConversationHistoryProvider.getHistory(userId, currentConversationId, mcpServerId)

        aiMessageService.record(
            userId,
            currentConversationId,
            modelId,
            MessageRole.USER,
            message,
            mcpServerId
        )

        val responses = chatClient.prompt()
            .system(systemPrompt)
            .messages(history)
            .user(message)
            .tools(*tools)
            .stream()
            .chatResponse()
            .publishOn(Schedulers.boundedElastic())

        val content = MessageAggregator()
            .aggregate(responses) { response ->
                DelegatingSecurityContextRunnable(
                    Runnable {
                        aiChatResponseHandler.completeResponse(
                            userId,
                            currentConversationId,
                            modelId,
                            response,
                            mcpServerId
                        )
                    },
                    securityContext
                ).run()
            }
            .mapNotNull { it.result?.output?.text }
            .filter { it.isNotEmpty() }

        return AiChatStreamResult(
            conversationId = currentConversationId,
            content = content
        )
    }

    private fun resolveConversation(
        conversationId: UUID?,
        message: String,
        mcpServerId: UUID?
    ): UUID {
        return conversationId ?: aiConversationService.create(
            CreateAiConversationRequest(message, mcpServerId)
        ).id
    }
}