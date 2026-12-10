package com.example.ticket.service


import com.example.ticket.dto.TicketResponse
import java.util.UUID

interface TicketService {
    fun getByCustomerId(customerId: UUID): List<TicketResponse>
}