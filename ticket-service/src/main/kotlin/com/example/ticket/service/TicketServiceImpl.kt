package com.example.ticket.service

import com.example.ticket.dto.TicketResponse
import com.example.ticket.dto.toResponse
import com.example.ticket.repository.TicketRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Service
@Transactional(readOnly = true)
class TicketServiceImpl(
    private val ticketRepository: TicketRepository
): TicketService  {

    override fun getByCustomerId(customerId: UUID): List<TicketResponse> {
        return ticketRepository.findAllByCustomerId(customerId)
            .map { it.toResponse() }
    }
}