package com.grafanaaiops.aiops.chat.conversation.api

import com.grafanaaiops.aiops.chat.conversation.dto.AiConversationResponse
import com.grafanaaiops.aiops.chat.conversation.dto.CreateAiConversationRequest
import com.grafanaaiops.aiops.chat.conversation.dto.UpdateAiConversationRequest
import com.grafanaaiops.aiops.chat.conversation.service.AiConversationService
import com.grafanaaiops.aiops.common.dto.ApiResponse
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.*
import java.util.UUID

@RestController
@RequestMapping("/api/ai/conversations")
@PreAuthorize("hasAnyRole('ADMIN', 'USER')")
class AiConversationController(
    private val aiConversationService: AiConversationService
) {

    @GetMapping
    fun findAll(): ResponseEntity<ApiResponse<List<AiConversationResponse>>> {
        return ResponseEntity.ok(
            ApiResponse(
                data = aiConversationService.findAll(),
                status = HttpStatus.OK.value()
            )
        )
    }

    @GetMapping("/{id}/messages")
    fun messages(@PathVariable id: UUID) =
        ApiResponse(data = aiConversationService.messages(id), status = HttpStatus.OK.value())

    @GetMapping("/{id}")
    fun findById(
        @PathVariable id: UUID
    ): ResponseEntity<ApiResponse<AiConversationResponse>> {
        return ResponseEntity.ok(
            ApiResponse(
                data = aiConversationService.findById(id),
                status = HttpStatus.OK.value()
            )
        )
    }

    @PostMapping
    fun create(
        @Valid @RequestBody request: CreateAiConversationRequest
    ): ResponseEntity<ApiResponse<AiConversationResponse>> {
        return ResponseEntity.status(HttpStatus.CREATED).body(
            ApiResponse(
                data = aiConversationService.create(request),
                message = "Conversation created successfully",
                status = HttpStatus.CREATED.value()
            )
        )
    }

    @PutMapping("/{id}")
    fun update(
        @PathVariable id: UUID,
        @Valid @RequestBody request: UpdateAiConversationRequest
    ): ResponseEntity<ApiResponse<AiConversationResponse>> {
        return ResponseEntity.ok(
            ApiResponse(
                data = aiConversationService.update(id, request),
                message = "Conversation updated successfully",
                status = HttpStatus.OK.value()
            )
        )
    }

    @DeleteMapping("/{id}")
    fun delete(
        @PathVariable id: UUID
    ): ResponseEntity<ApiResponse<Nothing>> {
        aiConversationService.delete(id)

        return ResponseEntity.ok(
            ApiResponse(
                data = null,
                message = "Conversation deleted successfully",
                status = HttpStatus.OK.value()
            )
        )
    }
}