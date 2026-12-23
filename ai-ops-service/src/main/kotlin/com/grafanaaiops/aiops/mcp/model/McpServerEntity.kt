package com.grafanaaiops.aiops.mcp.model

import com.grafanaaiops.aiops.common.model.BaseModel
import jakarta.persistence.*

@Entity
@Table(name = "mcp_servers")
class McpServerEntity(
    @Column(nullable = false, length = 100)
    var name: String,
    @Column(nullable = false, length = 50, updatable = false)
    val code: String,
    @Column(nullable = false)
    var enabled: Boolean = false,
    @Column(name = "base_url_ref", nullable = false, length = 128)
    var baseUrlRef: String = "app.mcp.servers.$code.base-url",
    @Column(name = "api_key_ref", length = 128)
    var apiKeyRef: String? = null,
    @Column(nullable = false)
    var endpoint: String = "/mcp"
) : BaseModel()
