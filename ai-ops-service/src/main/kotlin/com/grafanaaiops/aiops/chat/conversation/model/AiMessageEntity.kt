package com.grafanaaiops.aiops.chat.conversation.model

import com.grafanaaiops.aiops.chat.conversation.enum.MessageRole
import jakarta.persistence.*
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "ai_messages")
class AiMessageEntity(

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    var id: UUID? = null,

    @Column(name = "conversation_id", nullable = false)
    var conversationId: UUID,

    @Column(name = "model_id", nullable = false)
    var modelId: UUID,

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 20)
    var role: MessageRole,

    @Column(name = "content", nullable = false, columnDefinition = "TEXT")
    var content: String,

    @Column(name = "mcp_server_id")
    var mcpServerId: UUID? = null,

    @Column(name = "created_at", nullable = false)
    var createdAt: Instant = Instant.now()
)