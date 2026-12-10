package com.grafanaaiops.aiops.chat.config

import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport
import org.springframework.ai.mcp.customizer.McpClientCustomizer
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.net.http.HttpRequest

@Configuration
class GrafanaMcpConfiguration {

    @Bean
    fun grafanaMcpAuthCustomizer(
        @Value("\${app.grafana.mcp.token}") token: String
    ): McpClientCustomizer<HttpClientStreamableHttpTransport.Builder> {

        return McpClientCustomizer { connectionName, builder ->
            if (connectionName == "grafana") {
                builder.requestBuilder(
                    HttpRequest.newBuilder()
                        .header("Authorization", "Bearer $token")
                )
            }
        }
    }
}