package com.example.ticket.repository

import com.example.ticket.model.TicketEntity
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable

interface TicketRepository : JpaRepository<TicketEntity, UUID> {

    fun findAllByCustomerId(customerId: UUID): List<TicketEntity>
}