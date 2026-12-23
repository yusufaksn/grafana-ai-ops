package com.grafanaaiops.aiops.mcp.repository

import com.grafanaaiops.aiops.mcp.model.McpServerEntity
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface McpServerRepository : JpaRepository<McpServerEntity, UUID> {
    fun findAllByDeletedAtIsNullOrderByNameAsc(): List<McpServerEntity>
    fun findAllByEnabledTrueAndDeletedAtIsNull(): List<McpServerEntity>
    fun findByIdAndDeletedAtIsNull(id: UUID): McpServerEntity?
    fun findByCodeAndDeletedAtIsNull(code: String): McpServerEntity?
}
