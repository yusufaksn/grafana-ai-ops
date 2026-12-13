# Grafana AI Ops

AI-powered observability assistant for investigating application performance, service health, and database issues through natural-language questions.

## Demo

https://github.com/user-attachments/assets/f3f4d3fd-48f5-4549-8bb6-2c9d4bdf1a20


Grafana AI Ops combines Prometheus metrics and Loki logs through Grafana MCP with a Kotlin/Spring AI backend and an Angular web interface. It supports local and cloud LLMs, configurable system prompts, administrator-controlled MCP tools, and per-user token management.

## Features

- **Angular web UI:** AI chat with streaming responses, persistent conversations, and an administration panel.
- **Multi-provider and multi-model support:** Ollama, OpenAI, Anthropic Claude, and Google Gemini, with database-backed configuration and dynamic model selection per request.
- **System prompt management:** Administrators can manage prompts and select the default prompt without restarting the application.
- **Dynamic MCP tool management:** Automatic tool discovery and synchronization, availability tracking, manual synchronization, and administrator-controlled tool selection.
- **Token management:** Daily and monthly token quotas per user and model, persistent usage tracking, and date-filtered daily usage reports.
- **Authentication and authorization:** JWT authentication, `ADMIN` and `USER` roles, and administrator-only configuration management.
- **Observability:** Prometheus metrics, Loki logs, service health checks, and slow SQL investigation through read-only Grafana MCP tools.
- **Persistence and deployment:** Separate PostgreSQL databases, Flyway migrations, audit fields, soft deletion, and Docker Compose infrastructure.

## Architecture

```mermaid
flowchart TB
    UI["Angular Web UI<br/>AI Assistant · Admin Panel"]

    subgraph MODELS["LLM Providers · Dynamic per-request selection"]
        direction LR
        LOCAL["Ollama<br/>Host · Qwen3.5 9B"]
        OPENAI["OpenAI<br/>GPT"]
        CLAUDE["Anthropic<br/>Claude"]
        GEMINI["Google<br/>Gemini"]
    end

    subgraph COMPOSE["Docker Compose · grafana-ai-ops"]
        subgraph AI["AI & MCP Layer"]
            APP["AI Ops Service · :8081<br/>Kotlin / Spring Boot / Spring AI<br/>JWT · RBAC · AI orchestration"]
            FACTORY["Chat Model Factory<br/>Provider & model selection"]
            CONFIG["System Prompt Management<br/>Active default prompt"]
            REGISTRY["MCP Tool Registry<br/>Discovery · Sync · Enabled tools"]
            USAGE["Token Management<br/>Daily / monthly quotas · Usage reports"]
            HISTORY["Conversation Management<br/>Persistent history · Context"]
            AIDB[("AI Ops PostgreSQL 17 · :5433<br/>Users · Providers · Models · Prompts<br/>MCP Tools · Quotas · Usage · Conversations")]
            MCP["Grafana MCP · :8000<br/>Authenticated · Read-only"]
        end

        subgraph OBS["Observability Layer"]
            GRAFANA["Grafana · :3000"]
            PROM["Prometheus · :9090<br/>Metrics"]
            LOKI["Loki · :3100<br/>Logs"]
            ALLOY["Grafana Alloy<br/>Docker socket · Log collector"]
        end

        subgraph WORKLOAD["Monitored Workload"]
            TICKET["Ticket Service · :8080<br/>Spring Boot / Actuator"]
            DB[("Ticket PostgreSQL 17 · :5432")]
        end
    end

    UI <-->|"REST / SSE · JWT"| APP
    APP --> FACTORY
    APP --> CONFIG
    APP --> REGISTRY
    APP --> USAGE
    APP --> HISTORY
    FACTORY --> AIDB
    CONFIG --> AIDB
    REGISTRY --> AIDB
    USAGE --> AIDB
    HISTORY --> AIDB
    APP -->|"User management"| AIDB
    APP <-->|HTTP| LOCAL
    APP <-.->|HTTPS| OPENAI
    APP <-.->|HTTPS| CLAUDE
    APP <-.->|HTTPS| GEMINI
    REGISTRY <-->|"Tool discovery"| MCP
    APP <-->|"Streamable HTTP · Selected tools"| MCP
    MCP <-->|"Grafana API · Service account"| GRAFANA
    GRAFANA <-->|PromQL| PROM
    GRAFANA <-->|LogQL| LOKI
    PROM -->|Scrape metrics| TICKET
    TICKET -->|Container logs| ALLOY
    DB -->|Container logs| ALLOY
    ALLOY -->|Push logs| LOKI
    TICKET -->|JDBC| DB

    classDef client fill:#E2E8F0,stroke:#64748B,color:#0F172A
    classDef ai fill:#EDE9FE,stroke:#7C3AED,color:#2E1065,stroke-width:1.5px
    classDef local fill:#DCFCE7,stroke:#15803D,color:#14532D,stroke-width:1.5px
    classDef cloud fill:#F1F5F9,stroke:#64748B,color:#334155
    classDef obs fill:#CCFBF1,stroke:#0F766E,color:#134E4A
    classDef workload fill:#DBEAFE,stroke:#2563EB,color:#1E3A8A

    class UI client
    class APP,FACTORY,CONFIG,REGISTRY,USAGE,HISTORY,MCP,AIDB ai
    class LOCAL local
    class OPENAI,CLAUDE,GEMINI cloud
    class GRAFANA,PROM,LOKI,ALLOY obs
    class TICKET,DB workload

    style MODELS fill:#F8FAFC,stroke:#94A3B8,stroke-dasharray:5 4,color:#334155
    style COMPOSE fill:#F8FAFC,stroke:#64748B,stroke-width:1.5px,color:#0F172A
    style AI fill:#F5F3FF,stroke:#C4B5FD,color:#4C1D95
    style OBS fill:#F0FDFA,stroke:#99F6E4,color:#115E59
    style WORKLOAD fill:#EFF6FF,stroke:#93C5FD,color:#1E40AF
```

The AI Ops service checks the authenticated user's quota, resolves the selected provider and model, loads the default system prompt and conversation history, and supplies enabled, available MCP tools to the model. Spring AI orchestrates tool calls and response generation; completed responses and reported token usage are persisted in PostgreSQL.

Ollama runs on the host; cloud providers are optional. Database ports shown above are host ports. The default monitoring stack includes Prometheus and Loki.

## System Prompts & MCP Tools

**The system prompt is a critical part of the observability workflow.** It guides the model in selecting relevant data sources and tools, filtering by the target service, interpreting telemetry, and grounding findings in available evidence. Prompt quality can directly affect analysis accuracy, tool-calling behavior, response time, and token consumption.

Administrators can manage system prompts and choose the active default. The default prompt is loaded for each new chat request.

The MCP tool registry discovers tools at startup and synchronizes them weekly. Administrators can also trigger synchronization manually and enable or disable individual tools. Newly discovered tools are disabled by default; unavailable tools are excluded from model requests.

Only enabled and available tools are supplied to the model. Keeping the tool set focused on the monitoring environment reduces unnecessary tool definitions and may improve latency and token efficiency. Tool selection and the number of actual calls remain model-dependent.

![MCP tool selection in the admin panel](docs/images/tool-select.png)

## Token Management

Administrators configure daily and/or monthly token limits per user and model. At least one quota must be configured before a user can chat with that model.

- Recorded usage is checked before each chat request.
- Input, output, and total tokens are tracked for completed responses when usage metadata is available.
- The admin panel provides daily usage reports by user, provider, and model, with date filtering.
- Daily and monthly quota periods are calculated from stored usage without scheduled reset jobs.

Token quotas are **soft limits**. An accepted request can exceed its remaining quota, and concurrent requests may also exceed the configured limit. Failed or cancelled responses may not have complete usage accounting.

Token consumption depends on the selected model, system prompt, conversation history, and MCP tool calls. Users and operators are responsible for monitoring their usage and any associated provider charges. Application quotas do not guarantee a spending cap.

## Conversation Management

Conversations and completed assistant responses are stored in PostgreSQL. The assistant supports automatic conversation titles, conversation history, context-aware follow-up questions, and model switching. Conversation ownership is enforced on the server. Both JSON and SSE chat are supported.

## Technology Stack

**Frontend:** Angular, Angular Material, TypeScript, SCSS.

**Backend:** Kotlin, Java 21, Spring Boot, Spring AI, Spring Security, Spring Data JPA, PostgreSQL 17, Flyway.

**Observability & infrastructure:** Grafana MCP, Grafana, Prometheus, Loki, Grafana Alloy, Docker Compose.

## Getting Started

### 1. Configure the environment

Requires Docker with Docker Compose and either a local Ollama instance or a cloud LLM API key. Java 21 is required when running Spring Boot services on the host. Node.js and npm are required when running the Angular application locally.

Copy `.env.example` to `.env` in the project root and configure both PostgreSQL databases, Grafana, and provider connection settings.

Generate separate random secrets for `MCP_GRAFANA_SERVER_TOKEN` and `JWT_SECRET`:

```bash
openssl rand -hex 32
openssl rand -base64 32
```

Use the hexadecimal value for the MCP token and the Base64 value for the JWT secret. Configure the initial administrator:

```dotenv
ADMIN_SEED_ENABLED=true
ADMIN_USERNAME=admin
ADMIN_EMAIL=admin@example.com
ADMIN_PASSWORD=your-strong-password
JWT_SECRET=your-generated-base64-secret
JWT_ISSUER=grafana-ai-ops
JWT_EXPIRATION_SECONDS=3600
```

Choose an admin password of at least 12 characters. Keep real credentials in `.env`, not `.env.example`.

### 2. Start Grafana and the databases

```bash
docker compose up -d --build grafana prometheus loki alloy ai-ops-postgres
```

Open Grafana at [localhost:3000](http://localhost:3000) and verify the provisioned Prometheus (`http://prometheus:9090`) and Loki (`http://loki:3100`) datasources.

Under **Administration → Users and access → Service accounts**, create a service account with the **Viewer** role, generate its token, and set `GRAFANA_SERVICE_ACCOUNT_TOKEN` in `.env`.

If Compose requires this variable during initial startup, use a temporary placeholder and replace it with the actual token before starting Grafana MCP.

### 3. Configure AI providers

| Provider | Database code | Environment configuration |
|---|---|---|
| Ollama | `ollama` | `OLLAMA_BASE_URL` |
| OpenAI | `openai` | `OPENAI_API_KEY` |
| Anthropic | `anthropic` | `ANTHROPIC_API_KEY` |
| Google Gemini | `google-genai` | `GEMINI_API_KEY` |

Both the provider and the model must be enabled before use. Provider records store configuration references rather than API key values.

Ollama and `qwen3.5:9b` are enabled by default in the seed data. Start Ollama locally and pull the model:

```bash
ollama pull qwen3.5:9b
```

Cloud providers are optional and disabled by default. Configure their API keys and enable the desired provider and model. Select a model that supports tool calling. There is no global `AI_PROVIDER` setting; model selection is dynamic per request.

### 4. Start the application

```bash
docker compose up -d --build
```

For containerized AI Ops, use `ai-ops-postgres:5432` for its database, `http://mcp-grafana:8000` for MCP, and `http://host.docker.internal:11434` for host Ollama (host-gateway mapping may be required on Linux).

Alternatively, run the AI Ops service from its own directory using `./mvnw spring-boot:run` (Windows: `./mvnw.cmd spring-boot:run`) after starting the infrastructure and Grafana MCP.

Flyway initializes the AI Ops database. After the initial administrator has been seeded successfully, set `ADMIN_SEED_ENABLED=false`, remove the seed password, and restart or recreate the service.

Database-backed model, prompt, quota, and tool configuration changes do not require a restart. Environment variable changes require restarting or recreating the service.

Backend health: [localhost:8081/actuator/health](http://localhost:8081/actuator/health).

### 5. Start the web UI

For local frontend development, run the following from the Angular workspace:

```bash
npm ci
npx ng serve
```

Open [localhost:4200](http://localhost:4200) when using the default Angular development server configuration.

Sign in as the initial administrator, verify the default system prompt, enable the MCP tools needed for your environment, and configure a token quota for the selected user and model. Then open the AI assistant and start a conversation.

## Example: Slow SQL Investigation

To capture slow PostgreSQL queries from the Ticket Service database:

```bash
docker exec -it gao-postgres psql -U tickets -d tickets
```

```sql
ALTER SYSTEM SET log_min_duration_statement = '100ms';
SELECT pg_reload_conf();
```

Grafana Alloy forwards database logs to Loki. With the relevant Loki tools enabled, ask the assistant:

> Why are database queries slow in the Ticket Service?

Review the returned evidence before applying any recommendation.

## Security Notes

- Keep credentials and tokens out of version control. Rotate exposed secrets.
- User passwords are hashed with BCrypt. Administration is restricted to authorized users.
- Provider configuration references are validated against allowed configuration paths; API keys are not stored in provider records.
- Grafana MCP uses authenticated Streamable HTTP, read-only mode (`--disable-write`), a restricted tool allowlist, and a dedicated Viewer service account.
- Treat logs and tool results as untrusted data. Read-only tools do not eliminate prompt injection or data disclosure risks.
- Cloud LLMs may receive operational data and conversation context. Review sensitive data before enabling external processing.
- The Compose setup targets local development. Use TLS, restrict published ports, and protect Docker socket access in production.

## Roadmap (V2)

- Atomic token reservations and stricter concurrent quota enforcement.
- Improved usage accounting for failed or cancelled requests.
- Chat cancellation and reconnection to in-progress streams.
- Tool-calling and context optimization.

## Disclaimer

This project is intended for development and experimentation and has not been independently audited or certified for production use. AI-generated findings may be inaccurate or incomplete; verify them before taking operational action.

Operators are responsible for deployment, security, data privacy, usage monitoring, and third-party API costs. This project is independent and is not affiliated with or endorsed by Grafana Labs.

The software is provided on an "AS IS" BASIS, without warranties or conditions of any kind, as described in the Apache License 2.0. Limitations of liability are governed by that license and applicable law.

## License

Licensed under the [Apache License 2.0](LICENSE).

See [SECURITY.md](SECURITY.md) for security guidance and vulnerability reporting.


https://github.com/user-attachments/assets/22236590-6bd5-4b33-8a8e-cfe347387680

