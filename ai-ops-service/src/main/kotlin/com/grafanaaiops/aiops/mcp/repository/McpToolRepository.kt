package com.grafanaaiops.aiops.mcp.repository

import com.grafanaaiops.aiops.mcp.model.McpToolEntity
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface McpToolRepository : JpaRepository<McpToolEntity, UUID> {

    fun findByName(name: String): McpToolEntity?

    fun findAllByOrderByNameAsc(): List<McpToolEntity>

    fun findAllByAvailableTrue(): List<McpToolEntity>

    fun findAllByEnabledTrueAndAvailableTrue(): List<McpToolEntity>
}