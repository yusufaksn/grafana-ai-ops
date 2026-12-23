package com.grafanaaiops.aiops.mcp.model

import jakarta.persistence.*
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "mcp_tools")
class McpToolEntity(

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    var id: UUID? = null,

    @Column(nullable = false, length = 255)
    var name: String,

    @Column(name = "server_name", nullable = false, length = 128)
    var serverName: String = "grafana",

    @Column(columnDefinition = "TEXT")
    var description: String? = null,

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "input_schema", nullable = false, columnDefinition = "JSONB")
    var inputSchema: Map<String, Any?>,

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "JSONB")
    var annotations: Map<String, Any?>? = null,

    @Column(nullable = false)
    var enabled: Boolean = false,

    @Column(nullable = false)
    var available: Boolean = true,

    @Column(name = "last_synced_at", nullable = false)
    var lastSyncedAt: Instant = Instant.now(),

    @Column(name = "created_at", nullable = false, updatable = false)
    var createdAt: Instant = Instant.now(),

    @Column(name = "created_by", nullable = false, updatable = false, length = 100)
    var createdBy: String = "SYSTEM",

    @Column(name = "updated_at")
    var updatedAt: Instant? = null,

    @Column(name = "updated_by", length = 100)
    var updatedBy: String? = null

)