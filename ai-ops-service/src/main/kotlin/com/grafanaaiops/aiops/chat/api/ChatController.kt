package com.grafanaaiops.aiops.chat.api

import com.grafanaaiops.aiops.chat.service.AiOpsChatService
import jakarta.validation.Valid
import jakarta.validation.constraints.NotBlank
import org.springframework.http.MediaType
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.*
import reactor.core.publisher.Flux

@RestController
@RequestMapping("/api/ai")
@PreAuthorize("hasAnyRole('ADMIN', 'USER')")
class ChatController(
    private val aiOpsChatService: AiOpsChatService
) {

    @PostMapping("/chat")
    fun chat(
        @Valid @RequestBody request: ChatRequest
    ): ChatResponse {
        return ChatResponse(aiOpsChatService.chat(request.message))
    }

    @PostMapping(
        "/chat/stream",
        produces = [MediaType.TEXT_EVENT_STREAM_VALUE]
    )
    fun stream(
        @Valid @RequestBody request: ChatRequest
    ): Flux<String> {
        return aiOpsChatService.stream(request.message)
    }
}

data class ChatRequest(
    @field:NotBlank
    val message: String
)

data class ChatResponse(
    val response: String
)