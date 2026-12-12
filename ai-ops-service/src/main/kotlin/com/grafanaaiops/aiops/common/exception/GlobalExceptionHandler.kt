package com.grafanaaiops.aiops.common.exception

import com.grafanaaiops.aiops.common.dto.ApiResponse
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.server.ResponseStatusException

@RestControllerAdvice
class GlobalExceptionHandler {

    @ExceptionHandler(ResponseStatusException::class)
    fun handleResponseStatusException(
        ex: ResponseStatusException
    ): ResponseEntity<ApiResponse<Nothing>> {
        return ResponseEntity.status(ex.statusCode)
            .contentType(MediaType.APPLICATION_JSON)
            .body(
                ApiResponse(
                    data = null,
                    message = ex.reason ?: "Request failed",
                    status = ex.statusCode.value()
                )
            )
    }
}