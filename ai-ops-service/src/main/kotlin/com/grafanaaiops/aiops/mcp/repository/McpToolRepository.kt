package com.grafanaaiops.aiops.mcp.repository

import com.grafanaaiops.aiops.mcp.model.McpToolEntity
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import java.util.UUID

interface McpToolRepository : JpaRepository<McpToolEntity, UUID> {

    fun findAllByServerName(serverName: String): List<McpToolEntity>

    @Query("""
        select t from McpToolEntity t join McpServerEntity s on s.code = t.serverName
        where s.deletedAt is null order by t.serverName, t.name
    """)
    fun findManagedTools(): List<McpToolEntity>

    fun findAllByAvailableTrue(): List<McpToolEntity>

    @Query("""
        select t.serverName as serverName, t.name as name from McpToolEntity t
        join McpServerEntity s on s.code = t.serverName
        where t.enabled = true and t.available = true and s.enabled = true and s.deletedAt is null
    """)
    fun findActiveToolNames(): List<ActiveToolName>
}

interface ActiveToolName {
    val serverName: String
    val name: String
}