# Grafana AI Ops

AI-powered observability assistant for investigating application performance, service health, and database issues through natural-language questions.

Built with Kotlin, Spring Boot, Spring AI, and Grafana MCP, it combines Prometheus metrics and Loki logs with centralized AI orchestration and authenticated API access.

## Features

- Local and cloud LLM support: Ollama, OpenAI, Anthropic Claude, and Google Gemini.
- Centralized system prompts and restricted, read-only MCP tool access.
- JWT authentication and role-based access control (`ADMIN`, `USER`).
- Admin-only user management with BCrypt password hashing and soft deletion.
- JSON and Server-Sent Events (SSE) chat APIs.
- Separate PostgreSQL databases, Flyway migrations, and Docker Compose deployment.

## Architecture

```mermaid
flowchart TB
    CLIENT["API Client"]

    subgraph MODELS["LLM Providers · Select one at startup"]
        direction LR
        LOCAL["Ollama<br/>Local host · Qwen3.5 9B"]
        OPENAI["OpenAI<br/>GPT"]
        CLAUDE["Anthropic<br/>Claude"]
        GEMINI["Google<br/>Gemini"]
    end

    subgraph COMPOSE["Docker Compose · grafana-ai-ops"]
        subgraph AI["AI & MCP Layer"]
            APP["AI Ops Service · :8081<br/>Kotlin / Spring Boot / Spring AI<br/>JWT · User management<br/>System prompt · Tool allowlist"]
            AIDB[("AI Ops PostgreSQL 17<br/>:5433 · Users")]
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
    APP -->|JPA| AIDB
    APP <-->|"Default · HTTP"| LOCAL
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
    class APP,MCP,AIDB ai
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

The AI Ops service selects a single LLM provider at startup. Spring AI executes approved tools through Grafana MCP and returns an analysis based on the retrieved metrics and logs. Ollama runs on the host; cloud providers are optional. Database ports shown above are host ports.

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

Copy `.env.example` to `.env` in the project root and configure both PostgreSQL databases, Grafana, and the selected AI provider.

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

### 3. Select an AI provider

| Provider | `AI_PROVIDER` | Default model | API key |
|---|---|---|---|
| Ollama | `ollama` | `qwen3.5:9b` | Not required |
| OpenAI | `openai` | `gpt-5-mini` | `OPENAI_API_KEY` |
| Anthropic | `anthropic` | `claude-haiku-4-5` | `ANTHROPIC_API_KEY` |
| Google Gemini | `google-genai` | `gemini-2.5-flash` | `GEMINI_API_KEY` |

For Ollama, start the local instance and pull the model:

```bash
ollama pull qwen3.5:9b
```

Use a model that supports tool calling. Cloud providers may incur usage charges.

### 4. Start the application

```bash
docker compose up -d --build
```

For containerized AI Ops, pass the database, JWT, admin seed, MCP, and selected provider environment variables to the service. Use `ai-ops-postgres:5432` for its database, `http://mcp-grafana:8000` for MCP, and `http://host.docker.internal:11434` for host Ollama (host-gateway mapping may be required on Linux).

Alternatively, run the AI Ops service from its own directory with `./mvnw spring-boot:run` (Windows: `./mvnw.cmd spring-boot:run`) after starting the infrastructure and `mcp-grafana`.

Flyway initializes the AI Ops database. When seeding is enabled and no active admin exists, the application initializes the admin account. After a successful seed, set `ADMIN_SEED_ENABLED=false`, remove the seed password, and restart or recreate the AI Ops service.

Provider changes also require restarting or recreating the AI Ops service. Check health at [localhost:8081/actuator/health](http://localhost:8081/actuator/health).

## API

Base URL: `http://localhost:8081`

| Method | Endpoint | Access | Description |
|---|---|---|---|
| POST | `/api/auth/login` | Public | Obtain a JWT |
| POST | `/api/users` | ADMIN | Add a user |
| GET | `/api/users` | ADMIN | List users |
| PATCH | `/api/users/{id}` | ADMIN | Update a user |
| DELETE | `/api/users/{id}` | ADMIN | Soft delete a user |
| POST | `/api/ai/chat` | ADMIN / USER | JSON analysis |
| POST | `/api/ai/chat/stream` | ADMIN / USER | SSE analysis |

There is no public registration endpoint. Both roles use the same login endpoint.

### Login

```bash
curl -X POST http://localhost:8081/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"username":"admin","password":"your-admin-password"}'
```

Use the returned JWT as a Bearer token for protected requests.

### Chat

```bash
curl -X POST http://localhost:8081/api/ai/chat \
  -H 'Authorization: Bearer YOUR_JWT_TOKEN' \
  -H 'Content-Type: application/json' \
  -d '{"message":"Why is ticket-service slow?"}'
```

For streaming, use `/api/ai/chat/stream` with `curl -N` and the `Accept: text/event-stream` header.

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
- User passwords are hashed with BCrypt; user management is restricted to admins.
- Grafana MCP uses authenticated Streamable HTTP, `--disable-write`, a restricted tool allowlist, and a dedicated Viewer service account.
- Treat retrieved logs and tool results as untrusted data. Read-only tools do not eliminate prompt injection or data disclosure risks.
- Cloud LLMs may receive metrics, logs, and tool results. Review sensitive data before enabling external processing.
- The Compose setup targets local development. Use TLS and restrict published ports and Docker socket access in production.

## Repository Structure

```text
grafana-ai-ops/
├── ai-ops-service/       # AI orchestration, authentication and user management
├── ticket-service/       # Monitored application
├── infra/                # Grafana, Prometheus, Loki and Alloy configuration
├── docs/images/          # Screenshots
├── docker-compose.yml
├── .env.example
└── README.md
```

## Planned

- User-based token usage tracking and configurable daily/monthly quotas.
- Provider and model management for usage limits.
