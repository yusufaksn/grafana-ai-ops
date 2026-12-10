package com.example.ticket.dto

import com.example.ticket.model.TicketEntity
import java.time.Instant
import java.util.UUID

data class TicketResponse(
    val id: UUID?,
    val title: String,
    val status: String,
    val customerId: UUID,
    val createdAt: Instant?
)

fun TicketEntity.toResponse(): TicketResponse {
    return TicketResponse(
        id = id,
        title = title,
        status = status,
        customerId = customerId,
        createdAt = createdAt
    )
}