package com.grafanaaiops.aiops.controller

import com.grafanaaiops.aiops.service.AiOpsChatService
import org.springframework.http.MediaType
import org.springframework.web.bind.annotation.*
import reactor.core.publisher.Flux

@RestController
@RequestMapping("/api/ai")
class ChatController(
    private val aiOpsChatService: AiOpsChatService
) {

    @PostMapping("/chat")
    fun chat(@RequestBody request: ChatRequest): ChatResponse {
        return ChatResponse(aiOpsChatService.chat(request.message))
    }

    @PostMapping(
        "/chat/stream",
        produces = [MediaType.TEXT_EVENT_STREAM_VALUE]
    )
    fun stream(@RequestBody request: ChatRequest): Flux<String> {
        return aiOpsChatService.stream(request.message)
    }
}

data class ChatRequest(val message: String)
data class ChatResponse(val response: String)