package com.grafanaaiops.aiops.chat.api

import com.grafanaaiops.aiops.chat.dto.ChatRequest
import com.grafanaaiops.aiops.chat.dto.ChatResponse
import com.grafanaaiops.aiops.chat.service.AiOpsChatService
import com.grafanaaiops.aiops.common.dto.ApiResponse
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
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
    ): ResponseEntity<ApiResponse<ChatResponse>> {
        return ResponseEntity.ok(
            ApiResponse(
                data = ChatResponse(
                    aiOpsChatService.chat(request.modelId, request.message)
                ),
                message = "Analysis completed successfully",
                status = HttpStatus.OK.value()
            )
        )
    }

    @PostMapping(
        "/chat/stream",
        produces = [MediaType.TEXT_EVENT_STREAM_VALUE]
    )
    fun stream(
        @Valid @RequestBody request: ChatRequest
    ): ResponseEntity<Flux<String>> {
        return ResponseEntity.ok(
            aiOpsChatService.stream(request.modelId, request.message)
        )
    }
}

