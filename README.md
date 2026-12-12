# Grafana AI Ops

AI-powered observability assistant for investigating application performance, service health, and database issues through natural-language questions.

Built with Kotlin, Spring Boot, Spring AI, and Grafana MCP, it combines Prometheus metrics and Loki logs with dynamic AI model selection, token quota management, persistent conversation history, and authenticated API access.

## Features

- Local and cloud LLM support: Ollama, OpenAI, Anthropic Claude, and Google Gemini.
- Dynamic provider and model selection per request, backed by PostgreSQL.
- Centralized system prompts, question-based MCP tool selection, and restricted read-only tool access.
- JWT authentication, role-based access control (`ADMIN`, `USER`), and admin-only user management.
- User- and model-based daily/monthly token quotas with persistent usage tracking.
- Persistent conversations, automatic chat titles, and context-aware follow-up questions.
- JSON and Server-Sent Events (SSE) chat APIs with token usage tracking.
- Separate PostgreSQL databases, Flyway migrations, audit fields, soft deletion, and Docker Compose deployment.

## Architecture

```mermaid
flowchart TB
    CLIENT["API Client"]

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
            FACTORY["Chat Model Factory<br/>Dynamic provider & model selection"]
            USAGE["Token Management<br/>Daily / monthly quotas · Usage tracking"]
            HISTORY["Conversation Management<br/>Chat history · Context window"]
            AIDB[("AI Ops PostgreSQL 17 · :5433<br/>Users · Providers · Models<br/>Quotas · Usage · Conversations · Messages")]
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
            DB[("Ticket PostgreSQL 17<br/>:5432")]
        end
    end

    CLIENT -->|"REST / SSE · JWT"| APP
    APP -->|Build chat model| FACTORY
    APP --> USAGE
    APP --> HISTORY
    APP -->|"Users / model metadata"| AIDB
    USAGE -->|JPA| AIDB
    HISTORY -->|JPA| AIDB
    APP <-->|HTTP| LOCAL
    APP <-.->|HTTPS| OPENAI
    APP <-.->|HTTPS| CLAUDE
    APP <-.->|HTTPS| GEMINI
    APP <-->|"Streamable HTTP · Bearer token"| MCP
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

    class CLIENT client
    class APP,FACTORY,USAGE,HISTORY,MCP,AIDB ai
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

The AI Ops service resolves the selected model and its provider from PostgreSQL for each request. A shared factory builds the appropriate Spring AI chat model using connection settings from the environment. Spring AI executes selected Grafana MCP tools, while the application manages authentication, quotas, conversation context, and usage tracking.

Ollama runs on the host; cloud providers are optional. Database ports shown above are host ports. The default Compose stack includes Prometheus and Loki; Tempo tools require a configured Tempo datasource.

## Screenshots

### Service Analysis

![Service analysis](docs/images/ask-service-up.png)

### Slow Query Analysis

![Slow query analysis](docs/images/slow-query-analysis.png)

## Technology Stack

Kotlin, Java 21, Spring Boot, Spring AI, Spring Security, Spring Data JPA, PostgreSQL 17, Flyway, Grafana MCP, Prometheus, Loki, Grafana Alloy, Docker Compose.

## Getting Started

### 1. Configure the environment

Requires Docker with Docker Compose, and either a local Ollama instance or a cloud LLM API key. Java 21 is required when running the Spring Boot services on the host.

Copy `.env.example` to `.env` in the project root and configure both PostgreSQL databases, Grafana, and the provider connection settings.

Generate separate random secrets for `MCP_GRAFANA_SERVER_TOKEN` and `JWT_SECRET`. For example, with OpenSSL:

```bash
openssl rand -hex 32
openssl rand -base64 32
```

Use the hexadecimal value for the MCP token and the Base64 value for the JWT secret. Configure the initial admin and token expiration:

```dotenv
ADMIN_SEED_ENABLED=true
ADMIN_USERNAME=admin
ADMIN_EMAIL=admin@example.com
ADMIN_PASSWORD=your-strong-password
JWT_SECRET=your-generated-base64-secret
JWT_ISSUER=grafana-ai-ops
JWT_EXPIRATION_SECONDS=3600
```

Choose an admin password of at least 12 characters. Keep all real credentials in `.env`, not `.env.example`.

### 2. Start Grafana and the databases

```bash
docker compose up -d --build grafana prometheus loki alloy ai-ops-postgres
```

Open Grafana at [localhost:3000](http://localhost:3000). Verify the provisioned Prometheus (`http://prometheus:9090`) and Loki (`http://loki:3100`) datasources.

Under **Administration → Users and access → Service accounts**, create a service account with the **Viewer** role, generate its token, and set `GRAFANA_SERVICE_ACCOUNT_TOKEN` in `.env`.

If Compose requires this variable before Grafana is running, use a temporary placeholder for this initial startup step only. Replace it with the actual service account token before starting Grafana MCP.

### 3. Configure AI providers

| Provider | Database code | Environment configuration |
|---|---|---|
| Ollama | `ollama` | `OLLAMA_BASE_URL` |
| OpenAI | `openai` | `OPENAI_API_KEY` |
| Anthropic | `anthropic` | `ANTHROPIC_API_KEY` |
| Google Gemini | `google-genai` | `GEMINI_API_KEY` |

Providers and models are managed through PostgreSQL. Both must be enabled before they can be used. Provider records store configuration references rather than API key values.

Ollama and `qwen3.5:9b` are enabled by default in the seed data. Start a local Ollama instance and pull the model:

```bash
ollama pull qwen3.5:9b
```

Cloud providers are optional and disabled by default. Configure their API keys and enable the desired provider and model before use. Verify that the selected model ID is available through the provider's API and supports tool calling. Cloud providers may incur usage charges.

There is no startup-wide `AI_PROVIDER` setting or provider-specific model environment variable. The model is selected through `modelId` in each chat request.

### 4. Start the application

```bash
docker compose up -d --build
```

For containerized AI Ops, pass the database, JWT, admin seed, MCP, and provider connection environment variables to the service. Use `ai-ops-postgres:5432` for its database, `http://mcp-grafana:8000` for MCP, and `http://host.docker.internal:11434` for host Ollama (host-gateway mapping may be required on Linux).

Alternatively, run the AI Ops service from its own directory with `./mvnw spring-boot:run` (Windows: `./mvnw.cmd spring-boot:run`) after starting the infrastructure and `mcp-grafana`.

Flyway initializes the AI Ops database, including provider and model seed records. When seeding is enabled and no active admin exists, the application initializes the admin account. After a successful seed, set `ADMIN_SEED_ENABLED=false`, remove the seed password, and restart or recreate the AI Ops service.

Model selection and database-backed configuration changes do not require a service restart. Changes to environment variables, such as API keys, require restarting or recreating the service.

Check health at [localhost:8081/actuator/health](http://localhost:8081/actuator/health).

## Token Quota Management

Administrators configure token quotas per user and model, with daily and/or monthly limits. At least one quota must be configured before a user can send a chat request with that model.

- Quotas are checked before each chat request using recorded usage.
- Input, output, and total tokens reported by Spring AI are stored in PostgreSQL for completed JSON and streaming responses when usage metadata is available.
- MCP tool-calling rounds can increase the total token consumption; their usage is included when reported by Spring AI.
- Daily and monthly consumption are calculated in a single SQL query, supported by a composite index on user, model, and creation time.
- Quota periods follow UTC calendar boundaries. No scheduled reset job is required.
- Requests without a configured quota return `403 Forbidden`. Exhausted quotas return `429 Too Many Requests` with the next applicable reset time in the error message.

**Quota policy — Soft Limit:** An accepted request can finish even if its actual consumption exceeds the remaining quota. Subsequent requests are rejected once recorded usage reaches the limit. Concurrent requests may also exceed the quota. Atomic reservations and strict in-flight quota enforcement are not implemented in the current MVP.

Failed or cancelled streams and responses without complete usage metadata are not fully accounted for by the current completion-based tracking.

## Conversation Management

- A new conversation is created automatically when `conversationId` is omitted.
- The initial title is derived from the first user message and can be renamed later.
- User messages and completed assistant responses are stored in PostgreSQL.
- The latest 10 previous messages are included in the model context in chronological order.
- A conversation can be continued using its ID, including when switching models.
- Conversation ownership is enforced using the authenticated user ID.
- Raw MCP tool results are not replayed as conversation history. New findings should be verified using the relevant tools when fresh data is required.

The conversation history contributes to input token consumption. Streaming responses are aggregated for persistence without replacing the SSE response with a single buffered message.

## API

Base URL: `http://localhost:8081`

| Method | Endpoint | Access | Description |
|---|---|---|---|
| POST | `/api/auth/login` | Public | Obtain a JWT |
| POST | `/api/users` | ADMIN | Add a user |
| GET | `/api/users` | ADMIN | List users |
| PATCH | `/api/users/{id}` | ADMIN | Update a user |
| DELETE | `/api/users/{id}` | ADMIN | Soft delete a user |
| GET | `/api/admin/ai/models` | ADMIN | List AI models |
| GET | `/api/admin/ai/models/{id}` | ADMIN | Get an AI model |
| POST | `/api/admin/ai/models` | ADMIN | Add an AI model |
| PUT | `/api/admin/ai/models/{id}` | ADMIN | Update an AI model |
| DELETE | `/api/admin/ai/models/{id}` | ADMIN | Soft delete an AI model |
| GET | `/api/admin/ai/usage-limits` | ADMIN | List token quotas |
| GET | `/api/admin/ai/usage-limits/{id}` | ADMIN | Get a token quota |
| GET | `/api/admin/ai/usage-limits/user/{userId}` | ADMIN | List quotas by user |
| GET | `/api/admin/ai/usage-limits/model/{modelId}` | ADMIN | List quotas by model |
| POST | `/api/admin/ai/usage-limits` | ADMIN | Configure a token quota |
| PUT | `/api/admin/ai/usage-limits/{id}` | ADMIN | Update a token quota |
| DELETE | `/api/admin/ai/usage-limits/{id}` | ADMIN | Soft delete a token quota |
| POST | `/api/ai/chat` | ADMIN / USER | JSON analysis |
| POST | `/api/ai/chat/stream` | ADMIN / USER | SSE analysis |
| GET | `/api/ai/conversations` | ADMIN / USER | List own conversations |
| GET | `/api/ai/conversations/{id}` | ADMIN / USER | Get own conversation details |
| PUT | `/api/ai/conversations/{id}` | ADMIN / USER | Rename a conversation |
| DELETE | `/api/ai/conversations/{id}` | ADMIN / USER | Soft delete a conversation |

There is no public registration endpoint. Both roles use the same login endpoint. User identity for quota checks and conversation access is derived from the authenticated JWT, not from the chat request body.

### Login

```bash
curl -X POST http://localhost:8081/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"username":"admin","password":"your-admin-password"}'
```

Use the returned JWT as a Bearer token for protected requests.

### Configure a token quota

Get the target user ID from `/api/users` and the desired model ID from `/api/admin/ai/models`. Replace the placeholders below with those UUIDs.

```bash
curl -X POST http://localhost:8081/api/admin/ai/usage-limits \
  -H 'Authorization: Bearer YOUR_ADMIN_JWT_TOKEN' \
  -H 'Content-Type: application/json' \
  -d '{"userId":"USER_UUID","modelId":"MODEL_UUID","periodType":"DAILY","tokenLimit":50000}'
```

Use `MONTHLY` to configure a monthly quota. Admin users also need a quota for their selected model when using the chat API.

### Chat

Start a new conversation by sending a model ID and a message:

```bash
curl -X POST http://localhost:8081/api/ai/chat \
  -H 'Authorization: Bearer YOUR_JWT_TOKEN' \
  -H 'Content-Type: application/json' \
  -d '{"modelId":"MODEL_UUID","message":"What is the current status of the Ticket Service?"}'
```

The JSON response contains `data.conversationId` and `data.response`.

To continue the conversation, include the returned conversation ID:

```bash
curl -X POST http://localhost:8081/api/ai/chat \
  -H 'Authorization: Bearer YOUR_JWT_TOKEN' \
  -H 'Content-Type: application/json' \
  -d '{"modelId":"MODEL_UUID","conversationId":"CONVERSATION_UUID","message":"Summarize your previous analysis."}'
```

### Streaming

```bash
curl -i -N -X POST http://localhost:8081/api/ai/chat/stream \
  -H 'Authorization: Bearer YOUR_JWT_TOKEN' \
  -H 'Content-Type: application/json' \
  -H 'Accept: text/event-stream' \
  -d '{"modelId":"MODEL_UUID","message":"Why is the Ticket Service slow?"}'
```

Streaming responses return the conversation ID in the `X-Conversation-Id` response header. Include that ID in subsequent requests to continue the same conversation.

## Slow Query Analysis

To log slow PostgreSQL queries for investigation through Loki, connect to the Ticket Service database:

```bash
docker exec -it gao-postgres psql -U tickets -d tickets
```

```sql
ALTER SYSTEM SET log_min_duration_statement = '100ms';
SELECT pg_reload_conf();
```

Grafana Alloy forwards the database logs to Loki. Ask the AI Ops API whether there are any slow PostgreSQL queries.

## Security Notes

- Keep `.env`, API keys, JWT secrets, and Grafana/MCP tokens out of version control. Rotate exposed credentials.
- User passwords are hashed with BCrypt; user, model, and quota administration is restricted to admins.
- Provider configuration references are validated against allowed configuration paths. API keys are not stored in provider records.
- Grafana MCP uses authenticated Streamable HTTP, `--disable-write`, a restricted tool allowlist, and a dedicated Viewer service account.
- Treat retrieved logs and tool results as untrusted data. Read-only tools do not eliminate prompt injection or data disclosure risks.
- Conversation ownership is checked on the server; chat history may contain sensitive operational information.
- Cloud LLMs may receive metrics, logs, conversation context, and tool results. Review sensitive data before enabling external processing.
- The Compose setup targets local development. Use TLS and restrict published ports and Docker socket access in production.

## Repository Structure

```text
grafana-ai-ops/
├── ai-ops-service/       # AI orchestration, security, quotas and conversations
├── ticket-service/       # Monitored application
├── infra/                # Grafana, Prometheus, Loki and Alloy configuration
├── docs/images/          # Screenshots
├── docker-compose.yml
├── .env.example
└── README.md
```

## Planned

- Web UI for chat, conversation history, and administration.
- Expanded integration tests for provider selection, quotas, and conversation ownership.
- Atomic token reservations and stricter quota enforcement.
- Improved usage accounting for failed or cancelled streams.

## Disclaimer

This project is an open-source development and experimentation project. It has not been certified or independently audited for production use. AI-generated findings and recommendations may be inaccurate or incomplete; independently verify them before taking operational action.

Operators are responsible for deployment, access controls, secret management, data privacy, infrastructure changes, and third-party API costs. Application-level token quotas are soft limits and do not guarantee a spending cap.

This is an independent project and is not affiliated with, endorsed by, or officially supported by Grafana Labs.

The software is provided on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, as set out in the Apache License 2.0. Limitations of liability are governed by that license and applicable law.

## License

Licensed under the [Apache License 2.0](LICENSE).

See [SECURITY.md](SECURITY.md) for security guidance and vulnerability reporting.