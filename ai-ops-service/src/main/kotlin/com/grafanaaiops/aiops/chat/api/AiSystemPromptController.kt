package com.grafanaaiops.aiops.chat.api

import com.grafanaaiops.aiops.chat.dto.AiSystemPromptResponse
import com.grafanaaiops.aiops.chat.dto.CreateAiSystemPromptRequest
import com.grafanaaiops.aiops.chat.dto.UpdateAiSystemPromptRequest
import com.grafanaaiops.aiops.chat.service.AiSystemPromptService
import com.grafanaaiops.aiops.common.dto.ApiResponse
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.*
import java.util.UUID

@RestController
@RequestMapping("/api/admin/ai/system-prompts")
@PreAuthorize("hasRole('ADMIN')")
class AiSystemPromptController(
    private val aiSystemPromptService: AiSystemPromptService
) {

    @GetMapping
    fun findAll(): ResponseEntity<ApiResponse<List<AiSystemPromptResponse>>> {
        return ResponseEntity.ok(
            ApiResponse(
                data = aiSystemPromptService.findAll(),
                message = "System prompts retrieved successfully",
                status = HttpStatus.OK.value()
            )
        )
    }

    @GetMapping("/{id}")
    fun findById(
        @PathVariable id: UUID
    ): ResponseEntity<ApiResponse<AiSystemPromptResponse>> {
        return ResponseEntity.ok(
            ApiResponse(
                data = aiSystemPromptService.findById(id),
                message = "System prompt retrieved successfully",
                status = HttpStatus.OK.value()
            )
        )
    }

    @GetMapping("/default")
    fun findDefault(): ResponseEntity<ApiResponse<AiSystemPromptResponse>> {
        return ResponseEntity.ok(
            ApiResponse(
                data = aiSystemPromptService.findDefault(),
                message = "Default system prompt retrieved successfully",
                status = HttpStatus.OK.value()
            )
        )
    }

    @PostMapping
    fun create(
        @RequestBody @Valid request: CreateAiSystemPromptRequest
    ): ResponseEntity<ApiResponse<AiSystemPromptResponse>> {
        return ResponseEntity.status(HttpStatus.CREATED).body(
            ApiResponse(
                data = aiSystemPromptService.create(request),
                message = "System prompt created successfully",
                status = HttpStatus.CREATED.value()
            )
        )
    }

    @PutMapping("/{id}")
    fun update(
        @PathVariable id: UUID,
        @RequestBody @Valid request: UpdateAiSystemPromptRequest
    ): ResponseEntity<ApiResponse<AiSystemPromptResponse>> {
        return ResponseEntity.ok(
            ApiResponse(
                data = aiSystemPromptService.update(id, request),
                message = "System prompt updated successfully",
                status = HttpStatus.OK.value()
            )
        )
    }

    @DeleteMapping("/{id}")
    fun delete(
        @PathVariable id: UUID
    ): ResponseEntity<ApiResponse<Unit>> {
        aiSystemPromptService.delete(id)

        return ResponseEntity.ok(
            ApiResponse(
                data = Unit,
                message = "System prompt deleted successfully",
                status = HttpStatus.OK.value()
            )
        )
    }
}