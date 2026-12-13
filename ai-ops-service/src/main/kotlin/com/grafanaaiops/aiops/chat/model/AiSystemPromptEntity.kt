package com.grafanaaiops.aiops.chat.model

import com.grafanaaiops.aiops.common.model.BaseModel
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table

@Entity
@Table(name = "ai_system_prompts")
class AiSystemPromptEntity(

    @Column(nullable = false, length = 150)
    var name: String,

    @Column(columnDefinition = "TEXT")
    var description: String? = null,

    @Column(nullable = false, columnDefinition = "TEXT")
    var content: String,

    @Column(nullable = false)
    var enabled: Boolean = true,

    @Column(name = "is_default", nullable = false)
    var isDefault: Boolean = false

) : BaseModel()