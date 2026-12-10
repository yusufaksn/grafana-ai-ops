package com.example.ticket.api

import com.example.ticket.dto.TicketResponse
import com.example.ticket.service.TicketService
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
    ): List<TicketResponse> {
        return ticketService.getByCustomerId(customerId)
    }
}