package com.grafanaaiops.aiops.chat

import com.grafanaaiops.aiops.chat.component.AiChatClientProvider
import com.grafanaaiops.aiops.chat.component.AiChatResponseHandler
import com.grafanaaiops.aiops.chat.component.AiConversationHistoryProvider
import com.grafanaaiops.aiops.chat.conversation.dto.AiConversationResponse
import com.grafanaaiops.aiops.chat.conversation.dto.CreateAiConversationRequest
import com.grafanaaiops.aiops.chat.conversation.enum.MessageRole
import com.grafanaaiops.aiops.chat.conversation.service.AiConversationService
import com.grafanaaiops.aiops.chat.conversation.service.AiMessageService
import com.grafanaaiops.aiops.chat.dto.AiSystemPromptResponse
import com.grafanaaiops.aiops.chat.service.AiSystemPromptService
import com.grafanaaiops.aiops.chat.service.AiTokenUsageService
import com.grafanaaiops.aiops.chat.service.McpChatToolService
import com.grafanaaiops.aiops.chat.service.impl.AiOpsChatServiceImpl
import com.grafanaaiops.aiops.common.component.CurrentUserIdProvider
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.Answers
import org.mockito.InjectMocks
import org.mockito.Mock
import org.mockito.Mockito.*
import org.mockito.junit.jupiter.MockitoExtension
import org.springframework.ai.chat.client.ChatClient
import org.springframework.ai.chat.messages.AssistantMessage
import org.springframework.ai.chat.messages.Message
import org.springframework.ai.chat.messages.UserMessage
import org.springframework.ai.chat.model.ChatResponse
import org.springframework.ai.chat.model.Generation
import org.springframework.ai.tool.ToolCallback
import reactor.core.publisher.Flux
import java.time.Duration
import java.util.UUID

@ExtendWith(MockitoExtension::class)
class AiOpsChatServiceImplTest {

    @Mock
    private lateinit var mcpTools: McpChatToolService

    @Mock
    private lateinit var aiTokenUsageService: AiTokenUsageService

    @Mock
    private lateinit var currentUserIdProvider: CurrentUserIdProvider

    @Mock
    private lateinit var aiConversationService: AiConversationService

    @Mock
    private lateinit var aiMessageService: AiMessageService

    @Mock
    private lateinit var aiSystemPromptService: AiSystemPromptService

    @Mock
    private lateinit var aiConversationHistoryProvider: AiConversationHistoryProvider

    @Mock
    private lateinit var aiChatResponseHandler: AiChatResponseHandler

    @Mock
    private lateinit var aiChatClientProvider: AiChatClientProvider

    @Mock
    private lateinit var chatClient: ChatClient

    @Mock(answer = Answers.RETURNS_SELF)
    private lateinit var requestSpec: ChatClient.ChatClientRequestSpec

    @Mock
    private lateinit var callResponseSpec: ChatClient.CallResponseSpec

    @Mock
    private lateinit var streamResponseSpec: ChatClient.StreamResponseSpec

    @Mock
    private lateinit var systemPromptResponse: AiSystemPromptResponse

    @Mock
    private lateinit var conversationResponse: AiConversationResponse

    @Mock
    private lateinit var toolCallback: ToolCallback

    @InjectMocks
    private lateinit var service: AiOpsChatServiceImpl

    private val userId = UUID.randomUUID()
    private val modelId = UUID.randomUUID()
    private val conversationId = UUID.randomUUID()

    private val serverId = UUID.randomUUID()
    private val message = "Analyze CPU usage"
    private val systemPrompt = "You are an observability assistant."

    @Test
    fun `should create conversation and return chat response`() {
        preparePrompt()

        `when`(
            aiConversationService.create(
                CreateAiConversationRequest(message, serverId)
            )
        ).thenReturn(conversationResponse)

        `when`(conversationResponse.id)
            .thenReturn(conversationId)

        val response = createResponse("CPU usage is normal")

        prepareCall(response)

        val result = service.chat(modelId, message, null, serverId)

        assertEquals(conversationId, result.conversationId)
        assertEquals("CPU usage is normal", result.response)

        verify(aiConversationService).create(
            CreateAiConversationRequest(message, serverId)
        )

        verifyPrompt()

        verify(aiChatResponseHandler).completeResponse(
            userId,
            conversationId,
            modelId,
            response,
            serverId
        )
    }

    @Test
    fun `should continue existing conversation with history`() {
        val history = listOf<Message>(
            UserMessage("Check service health"),
            AssistantMessage("Service is healthy")
        )

        preparePrompt(history)

        val response = createResponse("CPU usage is 2 percent")

        prepareCall(response)

        val result = service.chat(
            modelId,
            message,
            conversationId,
            serverId
        )

        assertEquals(conversationId, result.conversationId)
        assertEquals("CPU usage is 2 percent", result.response)

        verifyNoInteractions(aiConversationService)

        verifyPrompt(history)

        verify(aiChatResponseHandler).completeResponse(
            userId,
            conversationId,
            modelId,
            response,
            serverId
        )
    }

    @Test
    fun `should return fallback when chat response is null`() {
        preparePrompt()
        prepareCall(null)

        val result = service.chat(
            modelId,
            message,
            conversationId,
            serverId
        )

        assertEquals(conversationId, result.conversationId)

        assertEquals(
            "Unable to generate an analysis result.",
            result.response
        )

        verifyNoInteractions(aiChatResponseHandler)
    }

    @Test
    fun `should reject chat when token limit is exceeded`() {
        prepareUserAndClient()

        doThrow(IllegalStateException("Token limit exceeded"))
            .`when`(aiTokenUsageService)
            .checkLimit(userId, modelId)

        assertThrows(IllegalStateException::class.java) {
            service.chat(modelId, message, null)
        }

        verify(aiTokenUsageService).checkLimit(userId, modelId)

        verifyNoInteractions(
            chatClient,
            aiConversationService,
            aiConversationHistoryProvider,
            aiMessageService,
            aiChatResponseHandler
        )
    }

    @Test
    fun `should stream response and complete aggregated response once`() {
        preparePrompt()

        `when`(requestSpec.stream())
            .thenReturn(streamResponseSpec)

        `when`(streamResponseSpec.chatResponse())
            .thenReturn(
                Flux.just(
                    createResponse("CPU"),
                    createResponse(""),
                    createResponse(" usage"),
                    createResponse(" is normal")
                )
            )

        val result = service.stream(
            modelId,
            message,
            conversationId,
            serverId
        )

        assertEquals(conversationId, result.conversationId)

        val chunks = result.content
            .collectList()
            .block(Duration.ofSeconds(5))

        assertEquals(
            listOf("CPU", " usage", " is normal"),
            chunks
        )

        verifyPrompt()

        val invocations = mockingDetails(aiChatResponseHandler)
            .invocations
            .filter { it.method.name == "completeResponse" }

        assertEquals(1, invocations.size)

        val invocation = invocations.single()

        assertEquals(userId, invocation.arguments[0])
        assertEquals(conversationId, invocation.arguments[1])
        assertEquals(modelId, invocation.arguments[2])
        assertEquals(serverId, invocation.arguments[4])

        val aggregatedResponse =
            invocation.arguments[3] as ChatResponse

        assertEquals(
            "CPU usage is normal",
            aggregatedResponse.result?.output?.text
        )
    }

    @Test
    fun `should reject stream when token limit is exceeded`() {
        prepareUserAndClient()

        doThrow(IllegalStateException("Token limit exceeded"))
            .`when`(aiTokenUsageService)
            .checkLimit(userId, modelId)

        assertThrows(IllegalStateException::class.java) {
            service.stream(modelId, message, null)
        }

        verify(aiTokenUsageService).checkLimit(userId, modelId)

        verifyNoInteractions(
            chatClient,
            aiConversationService,
            aiConversationHistoryProvider,
            aiMessageService,
            aiChatResponseHandler
        )
    }

    @Test
    fun `should propagate stream error without completing response`() {
        preparePrompt()

        `when`(requestSpec.stream())
            .thenReturn(streamResponseSpec)

        `when`(streamResponseSpec.chatResponse())
            .thenReturn(
                Flux.error(
                    IllegalStateException("Model connection failed")
                )
            )

        val result = service.stream(
            modelId,
            message,
            conversationId,
            serverId
        )

        val exception = assertThrows(IllegalStateException::class.java) {
            result.content.blockLast(Duration.ofSeconds(5))
        }

        assertEquals("Model connection failed", exception.message)

        verifyNoInteractions(aiChatResponseHandler)
    }

    private fun prepareUserAndClient() {
        `when`(currentUserIdProvider.getCurrentUserId())
            .thenReturn(userId)

        `when`(aiChatClientProvider.getChatClient(modelId))
            .thenReturn(chatClient)
    }

    private fun preparePrompt(
        history: List<Message> = emptyList()
    ) {
        prepareUserAndClient()

        `when`(
            aiConversationHistoryProvider.getHistory(
                userId,
                conversationId,
                serverId
            )
        ).thenReturn(history)

        `when`(aiSystemPromptService.findDefault())
            .thenReturn(systemPromptResponse)

        `when`(systemPromptResponse.content)
            .thenReturn(systemPrompt)

        `when`(mcpTools.select(serverId))
            .thenReturn(arrayOf(toolCallback))

        `when`(chatClient.prompt())
            .thenReturn(requestSpec)
    }

    private fun prepareCall(response: ChatResponse?) {
        `when`(requestSpec.call())
            .thenReturn(callResponseSpec)

        `when`(callResponseSpec.chatResponse())
            .thenReturn(response)
    }

    private fun verifyPrompt(
        history: List<Message> = emptyList()
    ) {
        verify(aiTokenUsageService).checkLimit(userId, modelId)

        verify(aiConversationHistoryProvider).getHistory(
            userId,
            conversationId,
            serverId
        )

        verify(aiMessageService).record(
            userId,
            conversationId,
            modelId,
            MessageRole.USER,
            message,
            serverId
        )

        verify(aiSystemPromptService).findDefault()
        verify(mcpTools).select(serverId)

        verify(requestSpec).system(systemPrompt)
        verify(requestSpec).messages(history)
        verify(requestSpec).user(message)
        verify(requestSpec).tools(toolCallback)
    }

    private fun createResponse(text: String): ChatResponse {
        return ChatResponse(
            listOf(
                Generation(AssistantMessage(text))
            )
        )
    }
}