package com.grafanaaiops.aiops.chat.service

import com.grafanaaiops.aiops.mcp.component.McpToolSelector
import org.springframework.ai.mcp.SyncMcpToolCallback
import org.springframework.ai.mcp.SyncMcpToolCallbackProvider
import org.springframework.ai.tool.ToolCallback
import org.springframework.stereotype.Service

@Service
class GrafanaToolService(
    private val provider: SyncMcpToolCallbackProvider,
    private val mcpToolSelector: McpToolSelector
) {

    fun select(): Array<ToolCallback> {
        val enabledNames = mcpToolSelector.getEnabledToolNames()

        if (enabledNames.isEmpty()) {
            return emptyArray()
        }

        return provider.toolCallbacks
            .filterIsInstance<SyncMcpToolCallback>()
            .filter { it.originalToolName in enabledNames }
            .toTypedArray()
    }
}