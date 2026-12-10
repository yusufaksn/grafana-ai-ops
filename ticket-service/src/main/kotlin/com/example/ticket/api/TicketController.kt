package com.example.ticket.api

import com.example.ticket.dto.ApiResponse
import com.example.ticket.dto.TicketResponse
import com.example.ticket.service.TicketService
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import java.util.UUID

@RestController
@RequestMapping("/api/tickets")
class TicketController(
    private val ticketService: TicketService
) {

    @GetMapping("/customer/{customerId}")
    fun getByCustomerId(
        @PathVariable customerId: UUID
    ): ResponseEntity<ApiResponse<List<TicketResponse>>> {
        return ResponseEntity.status(HttpStatus.OK).body(
            ApiResponse(
                data = ticketService.getByCustomerId(customerId),
                message = "Tickets retrieved successfully",
                status = HttpStatus.OK.value()
            )
        )
    }
}