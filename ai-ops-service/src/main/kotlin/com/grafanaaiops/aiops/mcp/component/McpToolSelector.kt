package com.grafanaaiops.aiops.mcp.component

import com.grafanaaiops.aiops.mcp.repository.McpToolRepository
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional

@Component
class McpToolSelector(
    private val repository: McpToolRepository
) {

    @Transactional(readOnly = true)
    fun getEnabledToolNames(): Set<String> {
        return repository.findAllByEnabledTrueAndAvailableTrue()
            .map { it.name }
            .toSet()
    }
}