# Grafana AI Ops

AI-powered observability assistant for investigating application performance, service health, and database issues through natural-language questions.

## Demo

https://github.com/user-attachments/assets/7f6680d6-6242-42f2-8cb5-1b2ba70aa107

Grafana AI Ops combines Prometheus metrics and Loki logs through Grafana MCP with a Kotlin/Spring AI backend and an Angular web interface. It supports local and cloud LLMs, multiple MCP server integrations, configurable system prompts, administrator-controlled MCP tools, and per-user token management.

## Features

- **Angular web UI:** AI chat with streaming responses, persistent conversations, and an administration panel.
- **Multi-provider and multi-model support:** Ollama, OpenAI, Anthropic Claude, and Google Gemini, with database-backed configuration and dynamic model selection per request.
- **System prompt management:** Administrators can manage prompts and select the default prompt without restarting the application.
- **Multi-MCP server support:** Register and manage multiple Streamable HTTP MCP servers, select the relevant server per chat request, and manage tool permissions independently for each server. Grafana MCP remains the default integration.
- **Dynamic MCP tool management:** Automatic tool discovery and synchronization, availability tracking, manual synchronization, and administrator-controlled tool selection.
- **Token management:** Daily and monthly token quotas per user and model, persistent usage tracking, and date-filtered daily usage reports.
- **Authentication and authorization:** JWT authentication, `ADMIN` and `USER` roles, and administrator-only configuration management.
- **Observability:** Prometheus metrics, Loki logs, service health checks, and slow SQL investigation through read-only Grafana MCP tools.
- **AI request tracing:** Inspect AI Ops requests, LLM calls, and MCP tool callback executions directly in Grafana Tempo, including span durations and the execution flow.
- **Persistence and deployment:** Separate PostgreSQL databases, Flyway migrations, audit fields, soft deletion, and Docker Compose infrastructure.

## Architecture

<p align="center">
  <img src="docs/images/architecture.png"
       alt="Grafana AI Ops — System Architecture"
       width="100%">
</p>

The AI Ops service checks the authenticated user's quota, resolves the selected provider and model, loads the default system prompt and conversation history, and supplies enabled, available tools from the selected MCP server to the model. Spring AI orchestrates tool calls and response generation; completed responses and reported token usage are persisted in PostgreSQL.

The multi-MCP architecture allows additional servers to be configured independently of Grafana. A chat request uses one selected MCP server at a time, or runs without MCP tools when no server is selected.

Ollama runs on the host; cloud providers are optional. Database ports shown above are host ports. The default monitoring stack includes Prometheus, Loki, and Tempo.

## System Prompts & MCP Tools

**The system prompt is a critical part of the observability workflow.** It guides the model in selecting relevant data sources and tools, filtering by the target service, interpreting telemetry, and grounding findings in available evidence. Prompt quality can directly affect analysis accuracy, tool-calling behavior, response time, and token consumption.

Administrators can manage system prompts and choose the active default. The default prompt is loaded for each new chat request.

The MCP tool registry discovers tools at startup and synchronizes them weekly. Administrators can also trigger synchronization manually and enable or disable individual tools. Newly discovered tools are disabled by default; unavailable tools are excluded from model requests.

Only enabled and available tools are supplied to the model. Keeping the tool set focused on the monitoring environment reduces unnecessary tool definitions and may improve latency and token efficiency. Tool selection and the number of actual calls remain model-dependent.

![MCP tool selection in the admin panel](docs/images/tool-select.png)

### Multi-MCP server management

**Admin → MCP Servers** controls which Streamable HTTP servers users may select. **Admin → MCP Tools** controls individual tools on those servers. In the assistant, choose one **MCP Server** or **No MCP**. A new chat preselects the only usable server when there is exactly one. A server needs a successful sync and at least one enabled tool to be usable.

The assistant restores the last server used when opening a conversation. Changing it affects subsequent messages. The transcript shows earlier messages across servers, while the model receives history and tools only for the current selection. If a saved server becomes unavailable, choose another server or **No MCP** to continue.

Migration V17 adds `mcp_server_id` to `ai_conversations` and `ai_messages`. Existing records keep a null ID because their original server cannot be inferred reliably. The chat API exposes enabled options through `GET /api/ai/mcp/servers`. Send `mcpServerId` when creating a conversation and on each regular or streaming chat request. A missing or null ID runs without MCP tools. The transcript endpoint `GET /api/ai/conversations/{id}/messages` checks conversation ownership.

Grafana is registered as enabled during migration V16 to preserve existing access. New servers start disabled. The database stores configuration references following the AI provider pattern. Credentials stay in the backend configuration.

1. Add a server under the existing `app.mcp.servers` section in `ai-ops-service/src/main/resources/application.yml`. For example, add `logs` alongside `grafana`.

   ```yaml
   app:
     mcp:
       servers:
         logs:
           base-url: ${MCP_LOGS_URL:https://logs.example.org}
           api-key: ${MCP_LOGS_TOKEN:}
   ```

2. Supply the environment variables to the backend process or its Compose service. Use read-only credentials. Restart after changing the YAML or environment.
3. Open **Admin → MCP Servers → Add Server**. Enter a display name, the matching code `logs` and the endpoint path, typically `/mcp`. The form derives `app.mcp.servers.logs.base-url` and `app.mcp.servers.logs.api-key`. Clear **Use a bearer token** for unauthenticated servers.
4. Select **Enable for all users** and save. The service discovers tools immediately. Enable the required tools in **MCP Tools**. Use **Sync Enabled Servers** to retry discovery if a server is unavailable.

Admin changes apply without restarting the backend. Disabling a server disconnects it while retaining its tool permissions. Deleting it or changing its endpoint or authentication mode clears those permissions. Use a new code when replacing a server with a different service. Review customized system prompts that restrict tool use to Grafana.

### Limiting model input

| Environment variable | Default | Effect |
| --- | ---: | --- |
| `CHAT_HISTORY_MAX_CHARS` | 12000 | Keeps the newest messages within the last ten, starting with a user message. Set to 0 to omit history. |
| `MCP_RESULT_MAX_CHARS` | 16000 | Limits each tool result and appends a truncation notice when shortened. Set to 0 to keep full results. |

These character limits reduce input size without changing stored messages or the current question. Token counts vary by model. Narrow the time range or filters if a tool result is truncated.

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

**Observability & infrastructure:** Grafana MCP, Grafana, Prometheus, Loki, Grafana Tempo, Grafana Alloy, Docker Compose.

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

**Local model considerations:** Response quality, tool selection, and multi-step analysis depend on the selected model. Smaller local models may occasionally need more specific prompts or provide less complete findings than more capable models. Both local and cloud models can be used effectively; choose a tool-calling model that fits your workload and available resources.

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
