package com.grafanaaiops.aiops.chat.conversation.model

import com.grafanaaiops.aiops.common.model.BaseModel
import jakarta.persistence.*
import java.util.UUID

@Entity
@Table(name = "ai_conversations")
class AiConversationEntity(

    @Column(name = "user_id", nullable = false)
    var userId: UUID,

    @Column(name = "title", nullable = false, length = 255)
    var title: String,

    @Column(name = "mcp_server_id")
    var mcpServerId: UUID? = null

) : BaseModel()