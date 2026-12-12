package com.grafanaaiops.aiops.chat.model

import jakarta.persistence.*
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "ai_token_usages")
class AiTokenUsageEntity(

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    var id: UUID? = null,

    @Column(name = "user_id", nullable = false)
    var userId: UUID,

    @Column(name = "model_id", nullable = false)
    var modelId: UUID,

    @Column(name = "input_tokens", nullable = false)
    var inputTokens: Long,

    @Column(name = "output_tokens", nullable = false)
    var outputTokens: Long,

    @Column(name = "total_tokens", nullable = false)
    var totalTokens: Long,

    @Column(name = "created_at", nullable = false)
    var createdAt: Instant = Instant.now(),

    @Column(name = "updated_at")
    var updatedAt: Instant? = null,

    @Column(name = "deleted_at")
    var deletedAt: Instant? = null
)