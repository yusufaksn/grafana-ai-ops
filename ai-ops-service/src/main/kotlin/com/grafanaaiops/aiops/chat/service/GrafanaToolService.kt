package com.grafanaaiops.aiops.chat.service

import org.springframework.ai.mcp.SyncMcpToolCallbackProvider
import org.springframework.ai.tool.ToolCallback
import org.springframework.stereotype.Service

@Service
class GrafanaToolService(provider: SyncMcpToolCallbackProvider) {

    private val tools = provider.toolCallbacks.associateBy {
        it.toolDefinition.name()
    }

    private val loki = listOf(
        "query_loki_logs",
        "list_loki_label_names",
        "list_loki_label_values"
    )

    private val prometheus = listOf(
        "query_prometheus",
        "query_prometheus_histogram",
        "list_prometheus_metric_names",
        "list_prometheus_label_names",
        "list_prometheus_label_values"
    )

    private val tempo = listOf(
        "search_tempo_traces",
        "get_tempo_trace",
        "query_tempo_exceptions",
        "query_tempo_metrics"
    )

    fun select(question: String): Array<ToolCallback> {
        val q = question.lowercase()
        val selected = linkedSetOf("list_datasources")

        val infrastructureCheck = listOf(
            "infrastructure",
            "system health",
            "health check",
            "overall health",
            "system status",
            "altyapı",
            "sistem sağlığı",
            "sistem durumu",
            "genel durum",
            "sağlık kontrolü"
        ).any { it in q }

        if (infrastructureCheck) {
            selected.addAll(prometheus)
            selected.addAll(loki)

            return selected.mapNotNull { tools[it] }.toTypedArray()
        }

        val availabilityCheck = listOf(
            "current status",
            "service status",
            "health status",
            "is running",
            "is available",
            "çalışıyor mu",
            "ayakta mı",
            "servis durumu",
            "durumu nedir"
        ).any { it in q }

        val detailedAnalysis = listOf(
            "log", "error", "hata", "exception",
            "performance", "performans", "latency",
            "trace", "cpu", "memory", "yavaş",
            "sql", "query", "sorgu"
        ).any { it in q }

        if (availabilityCheck && !detailedAnalysis) {
            selected.add("query_prometheus")
            selected.add("list_prometheus_label_values")

            return selected.mapNotNull { tools[it] }.toTypedArray()
        }

        val serviceAnalysis = listOf(
            "/api/", "endpoint", "port",
            "service", "servis", "yavaş",
            "performance", "performans",
            "latency", "response time", "response süresi"
        ).any { it in q }

        if (serviceAnalysis) {
            selected.addAll(loki)
            selected.addAll(prometheus)
            selected.addAll(tempo)
        } else {
            if (listOf(
                    "log", "loki", "sql", "postgres",
                    "database", "veritabanı", "sorgu", "query",
                    "error", "hata", "exception", "slow query"
                ).any { it in q }
            ) {
                selected.addAll(loki)
            }

            if (listOf(
                    "cpu", "ram", "memory", "bellek",
                    "hikari", "connection pool",
                    "metric", "metrik", "prometheus",
                    "disk", "load", "yük", "resource", "kaynak"
                ).any { it in q }
            ) {
                selected.addAll(prometheus)
            }

            if (listOf(
                    "trace", "tempo", "span",
                    "distributed tracing", "distributed trace",
                    "transaction trace", "işlem izi"
                ).any { it in q }
            ) {
                selected.addAll(tempo)
            }
        }

        return selected.mapNotNull { tools[it] }.toTypedArray()
    }
}