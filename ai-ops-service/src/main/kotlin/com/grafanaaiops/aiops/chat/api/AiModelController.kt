package com.grafanaaiops.aiops.chat.api

import com.grafanaaiops.aiops.common.dto.ApiResponse
import com.grafanaaiops.aiops.chat.dto.AiModelResponse
import com.grafanaaiops.aiops.chat.dto.CreateAiModelRequest
import com.grafanaaiops.aiops.chat.dto.UpdateAiModelRequest
import com.grafanaaiops.aiops.chat.service.AiModelService
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.*
import java.util.UUID

@RestController
@RequestMapping("/api/admin/ai/models")
@PreAuthorize("hasRole('ADMIN')")
class AiModelController(
    private val aiModelService: AiModelService
) {

    @GetMapping
    fun findAll(): ResponseEntity<ApiResponse<List<AiModelResponse>>> {
        return ResponseEntity.ok(
            ApiResponse(
                data = aiModelService.findAll(),
                message = "AI models retrieved successfully",
                status = HttpStatus.OK.value()
            )
        )
    }

    @GetMapping("/{id}")
    fun findById(
        @PathVariable id: UUID
    ): ResponseEntity<ApiResponse<AiModelResponse>> {
        return ResponseEntity.ok(
            ApiResponse(
                data = aiModelService.findById(id),
                message = "AI model retrieved successfully",
                status = HttpStatus.OK.value()
            )
        )
    }

    @PostMapping
    fun create(
        @Valid @RequestBody request: CreateAiModelRequest
    ): ResponseEntity<ApiResponse<AiModelResponse>> {
        return ResponseEntity.status(HttpStatus.CREATED).body(
            ApiResponse(
                data = aiModelService.create(request),
                message = "AI model created successfully",
                status = HttpStatus.CREATED.value()
            )
        )
    }

    @PutMapping("/{id}")
    fun update(
        @PathVariable id: UUID,
        @Valid @RequestBody request: UpdateAiModelRequest
    ): ResponseEntity<ApiResponse<AiModelResponse>> {
        return ResponseEntity.ok(
            ApiResponse(
                data = aiModelService.update(id, request),
                message = "AI model updated successfully",
                status = HttpStatus.OK.value()
            )
        )
    }

    @DeleteMapping("/{id}")
    fun delete(
        @PathVariable id: UUID
    ): ResponseEntity<ApiResponse<Unit>> {
        aiModelService.delete(id)

        return ResponseEntity.ok(
            ApiResponse(
                data = Unit,
                message = "AI model deleted successfully",
                status = HttpStatus.OK.value()
            )
        )
    }
}