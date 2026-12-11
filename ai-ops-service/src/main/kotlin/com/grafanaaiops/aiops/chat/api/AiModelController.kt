package com.grafanaaiops.aiops.chat.api

import com.grafanaaiops.aiops.common.dto.ApiResponse
import com.grafanaaiops.aiops.chat.dto.AiUsageLimitResponse
import com.grafanaaiops.aiops.chat.dto.CreateAiUsageLimitRequest
import com.grafanaaiops.aiops.chat.dto.UpdateAiUsageLimitRequest
import com.grafanaaiops.aiops.chat.service.AiUsageLimitService
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.*
import java.util.UUID

@RestController
@RequestMapping("/api/admin/ai/usage-limits")
@PreAuthorize("hasRole('ADMIN')")
class AiUsageLimitController(
    private val aiUsageLimitService: AiUsageLimitService
) {

    @GetMapping
    fun findAll(): ResponseEntity<ApiResponse<List<AiUsageLimitResponse>>> {
        return ResponseEntity.ok(
            ApiResponse(
                data = aiUsageLimitService.findAll(),
                message = "AI usage limits retrieved successfully",
                status = HttpStatus.OK.value()
            )
        )
    }

    @GetMapping("/{id}")
    fun findById(
        @PathVariable id: UUID
    ): ResponseEntity<ApiResponse<AiUsageLimitResponse>> {
        return ResponseEntity.ok(
            ApiResponse(
                data = aiUsageLimitService.findById(id),
                message = "AI usage limit retrieved successfully",
                status = HttpStatus.OK.value()
            )
        )
    }

    @GetMapping("/user/{userId}")
    fun findAllByUserId(
        @PathVariable userId: UUID
    ): ResponseEntity<ApiResponse<List<AiUsageLimitResponse>>> {
        return ResponseEntity.ok(
            ApiResponse(
                data = aiUsageLimitService.findAllByUserId(userId),
                message = "User AI usage limits retrieved successfully",
                status = HttpStatus.OK.value()
            )
        )
    }

    @GetMapping("/model/{modelId}")
    fun findAllByModelId(
        @PathVariable modelId: UUID
    ): ResponseEntity<ApiResponse<List<AiUsageLimitResponse>>> {
        return ResponseEntity.ok(
            ApiResponse(
                data = aiUsageLimitService.findAllByModelId(modelId),
                message = "Model AI usage limits retrieved successfully",
                status = HttpStatus.OK.value()
            )
        )
    }

    @PostMapping
    fun create(
        @Valid @RequestBody request: CreateAiUsageLimitRequest
    ): ResponseEntity<ApiResponse<AiUsageLimitResponse>> {
        return ResponseEntity.status(HttpStatus.CREATED).body(
            ApiResponse(
                data = aiUsageLimitService.save(request),
                message = "AI usage limit created successfully",
                status = HttpStatus.CREATED.value()
            )
        )
    }

    @PutMapping("/{id}")
    fun update(
        @PathVariable id: UUID,
        @Valid @RequestBody request: UpdateAiUsageLimitRequest
    ): ResponseEntity<ApiResponse<AiUsageLimitResponse>> {
        return ResponseEntity.ok(
            ApiResponse(
                data = aiUsageLimitService.update(id, request),
                message = "AI usage limit updated successfully",
                status = HttpStatus.OK.value()
            )
        )
    }

    @DeleteMapping("/{id}")
    fun delete(
        @PathVariable id: UUID
    ): ResponseEntity<ApiResponse<Unit>> {
        aiUsageLimitService.deleteById(id)

        return ResponseEntity.ok(
            ApiResponse(
                data = Unit,
                message = "AI usage limit deleted successfully",
                status = HttpStatus.OK.value()
            )
        )
    }
}