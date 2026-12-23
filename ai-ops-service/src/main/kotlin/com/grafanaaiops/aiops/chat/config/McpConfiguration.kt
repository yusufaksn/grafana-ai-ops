package com.grafanaaiops.aiops.chat.config

import com.grafanaaiops.aiops.mcp.model.McpServerEntity
import io.modelcontextprotocol.client.McpClient
import io.modelcontextprotocol.client.McpSyncClient
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport
import io.modelcontextprotocol.spec.McpSchema
import org.springframework.core.env.Environment
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Component
import org.springframework.web.server.ResponseStatusException
import java.net.URI
import java.net.http.HttpRequest
import java.time.Duration

@Component
class McpConfiguration(private val environment: Environment) {
    fun validate(server: McpServerEntity) {
        val prefix = "app.mcp.servers.${server.code}"
        if (server.baseUrlRef != "$prefix.base-url" ||
            (server.apiKeyRef != null && server.apiKeyRef != "$prefix.api-key")) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid MCP configuration reference")
        }
        if (!server.enabled) return
        val url = runCatching { URI(resolve(server.baseUrlRef)) }.getOrNull()
        if (url == null || url.scheme !in setOf("https", "http") || url.host == null ||
            url.userInfo != null || url.query != null || url.fragment != null) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Missing or invalid ${server.baseUrlRef}")
        }
        server.apiKeyRef?.let { resolve(it) }
    }

    fun create(server: McpServerEntity): McpSyncClient {
        check(server.enabled && server.deletedAt == null)
        validate(server)
        val transport = HttpClientStreamableHttpTransport.builder(resolve(server.baseUrlRef))
            .endpoint(server.endpoint)
        server.apiKeyRef?.let { ref ->
            transport.requestBuilder(HttpRequest.newBuilder().header("Authorization", "Bearer ${resolve(ref)}"))
        }
        return McpClient.sync(transport.build())
            .clientInfo(McpSchema.Implementation.builder("ai-ops-service", "0.0.1").title(server.code).build())
            .requestTimeout(Duration.ofSeconds(30))
            .build()
    }

    private fun resolve(ref: String): String =
        environment.getProperty(ref)?.takeIf { it.isNotBlank() }
            ?: throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Missing configuration: $ref")
}
