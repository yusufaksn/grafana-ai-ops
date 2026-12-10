package com.example.ticket.model

import jakarta.persistence.*
import org.hibernate.annotations.CreationTimestamp
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "tickets")
class TicketEntity(

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    var id: UUID? = null,

    @Column(nullable = false, length = 255)
    var title: String = "",

    @Column(nullable = false, length = 20)
    var status: String = "",

    @Column(name = "customer_id", nullable = false)
    var customerId: UUID,

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    var createdAt: Instant? = null
)