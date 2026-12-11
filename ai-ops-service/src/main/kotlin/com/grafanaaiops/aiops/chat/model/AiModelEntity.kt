package com.grafanaaiops.aiops.chat.model

import com.grafanaaiops.aiops.common.model.BaseModel
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.util.UUID

@Entity
@Table(name = "ai_models")
class AiModelEntity(

    @Column(name = "provider_id", nullable = false)
    var providerId: UUID,

    @Column(nullable = false, length = 150)
    var name: String,

    @Column(name = "display_name", nullable = false, length = 150)
    var displayName: String,

    @Column(nullable = false)
    var enabled: Boolean = true,

    @Column(name = "is_default", nullable = false)
    var isDefault: Boolean = false

) : BaseModel()