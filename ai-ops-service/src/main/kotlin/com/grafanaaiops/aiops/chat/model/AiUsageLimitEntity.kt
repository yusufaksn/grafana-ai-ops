package com.grafanaaiops.aiops.chat.model

import com.grafanaaiops.aiops.chat.enum.UsagePeriodType
import com.grafanaaiops.aiops.common.model.BaseModel
import jakarta.persistence.*
import java.util.UUID

@Entity
@Table(name = "ai_usage_limits")
class AiUsageLimitEntity(

    @Column(name = "user_id", nullable = false)
    var userId: UUID,

    @Column(name = "model_id", nullable = false)
    var modelId: UUID,

    @Enumerated(EnumType.STRING)
    @Column(name = "period_type", nullable = false, length = 20)
    var periodType: UsagePeriodType,

    @Column(name = "token_limit", nullable = false)
    var tokenLimit: Long

) : BaseModel()