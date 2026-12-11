package com.grafanaaiops.aiops.chat.model

import com.grafanaaiops.aiops.common.model.BaseModel
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table

@Entity
@Table(name = "ai_providers")
class AiProviderEntity(

    @Column(nullable = false, length = 100)
    var name: String,

    @Column(nullable = false, length = 50)
    var code: String,

    @Column(nullable = false)
    var enabled: Boolean = true,

    @Column(name = "api_key_ref", length = 100)
    var apiKeyRef: String? = null,

    @Column(name = "base_url_ref", length = 100)
    var baseUrlRef: String? = null

) : BaseModel()