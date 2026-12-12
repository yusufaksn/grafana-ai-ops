package com.grafanaaiops.aiops.chat.api

import com.grafanaaiops.aiops.chat.dto.AiProviderResponse
import com.grafanaaiops.aiops.chat.dto.CreateAiProviderRequest
import com.grafanaaiops.aiops.chat.dto.UpdateAiProviderRequest
import com.grafanaaiops.aiops.chat.service.AiProviderService
import com.grafanaaiops.aiops.common.dto.ApiResponse
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.*
import java.util.UUID

@RestController
@RequestMapping("/api/admin/ai/providers")
@PreAuthorize("hasRole('ADMIN')")
class AiProviderController(
    private val aiProviderService: AiProviderService
) {

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'USER')")
    fun findAll(): ResponseEntity<ApiResponse<List<AiProviderResponse>>> {
        return ResponseEntity.ok(
            ApiResponse(
                data = aiProviderService.findAll(),
                message = "AI providers retrieved successfully",
                status = HttpStatus.OK.value()
            )
        )
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'USER')")
    fun findById(
        @PathVariable id: UUID
    ): ResponseEntity<ApiResponse<AiProviderResponse>> {
        return ResponseEntity.ok(
            ApiResponse(
                data = aiProviderService.findById(id),
                message = "AI provider retrieved successfully",
                status = HttpStatus.OK.value()
            )
        )
    }

    @PostMapping
    fun create(
        @Valid @RequestBody request: CreateAiProviderRequest
    ): ResponseEntity<ApiResponse<AiProviderResponse>> {
        return ResponseEntity.status(HttpStatus.CREATED).body(
            ApiResponse(
                data = aiProviderService.create(request),
                message = "AI provider created successfully",
                status = HttpStatus.CREATED.value()
            )
        )
    }

    @PutMapping("/{id}")
    fun update(
        @PathVariable id: UUID,
        @Valid @RequestBody request: UpdateAiProviderRequest
    ): ResponseEntity<ApiResponse<AiProviderResponse>> {
        return ResponseEntity.ok(
            ApiResponse(
                data = aiProviderService.update(id, request),
                message = "AI provider updated successfully",
                status = HttpStatus.OK.value()
            )
        )
    }

    @DeleteMapping("/{id}")
    fun delete(
        @PathVariable id: UUID
    ): ResponseEntity<ApiResponse<Unit>> {

        aiProviderService.delete(id)

        return ResponseEntity.ok(
            ApiResponse(
                data = Unit,
                message = "AI provider deleted successfully",
                status = HttpStatus.OK.value()
            )
        )
    }
}