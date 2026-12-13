package com.grafanaaiops.aiops.chat.api

import com.grafanaaiops.aiops.chat.dto.AiTokenUsageReportProjection
import com.grafanaaiops.aiops.chat.service.AiTokenUsageService
import com.grafanaaiops.aiops.common.dto.ApiResponse
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.*
import java.time.Instant

@RestController
@RequestMapping("/api/admin/ai/token-usages")
@PreAuthorize("hasRole('ADMIN')")
class AiTokenUsageController(
    private val aiTokenUsageService: AiTokenUsageService
) {

    @GetMapping("/report")
    fun findUsageReport(
        @RequestParam startDate: Instant,
        @RequestParam endDate: Instant
    ): ResponseEntity<ApiResponse<List<AiTokenUsageReportProjection>>> {
        return ResponseEntity.ok(
            ApiResponse(
                data = aiTokenUsageService.findUsageReport(startDate, endDate),
                message = "Token usage report retrieved successfully",
                status = HttpStatus.OK.value()
            )
        )
    }
}