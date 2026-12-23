package com.grafanaaiops.aiops.mcp.component

import com.grafanaaiops.aiops.mcp.repository.McpToolRepository
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional

@Component
class McpToolSelector(
    private val repository: McpToolRepository
) {

    @Transactional(readOnly = true)
    fun getEnabledToolNames(): Map<String, Set<String>> {
        return repository.findActiveToolNames()
            .groupBy({ it.serverName }, { it.name })
            .mapValues { it.value.toSet() }
    }
}