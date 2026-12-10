package com.grafanaaiops.aiops

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication
class AiOpsServiceApplication

fun main(args: Array<String>) {
	runApplication<AiOpsServiceApplication>(*args)
}
