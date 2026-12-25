# Local development

## Prerequisites

- Docker Desktop with Docker Compose enabled (recommended local path)
- Git
- Optional for running components individually: JDK 25, Maven 3.9+, Python 3.14, and Node.js 24 LTS

## Start the initial application

From the repository root:

    docker compose up --build

Wait for the API and web containers to become healthy, then open:

- Web UI: http://localhost:5173
- Discovery API: http://localhost:8080/api/v1/resources
- Health: http://localhost:8080/actuator/health

PostgreSQL is exposed on port 5432 for local debugging. The default development password is not suitable for deployment. For a local override, set POSTGRES_PASSWORD before running Compose.

The migration inserts three clearly labelled demo entries. They are not live agents, MCP servers, or API integrations.

To stop the stack:

    docker compose down

To remove the local database volume and all local database data:

    docker compose down -v

The optional OpenSearch service can be started with:

    docker compose --profile search up --build

OpenSearch is included as an optional local dependency for the planned search-index adapter. The first API implementation queries PostgreSQL directly; the OpenSearch projection is not yet wired into query handling.

## Authenticated resource ingestion

The internal ingestion endpoint is `POST /api/v1/ingestion/resources`. It is disabled unless the API is configured with `AGENTVERSE_INGESTION_API_KEY`.

For a local end-to-end run, generate a random secret of at least 32 bytes and set it in the same PowerShell session before starting Docker Compose:

    $env:AGENTVERSE_INGESTION_API_KEY = "replace-with-a-long-random-secret"
    docker compose up --build

In the crawler's PowerShell session, set the exact same value and submit a local descriptor:

    $env:AGENTVERSE_INGESTION_API_KEY = "replace-with-a-long-random-secret"
    $env:PYTHONPATH = "src"
    python -m agentverse_crawler.cli fixtures/a2a-agent-card.json --source-url https://agent.example.org/.well-known/agent-card.json --api-url http://localhost:8080/api/v1/ingestion/resources

The crawler sends the key in the `X-AgentVerse-Ingestion-Key` request header. Do not commit real secrets to the repository, put them in URLs, or expose the development Compose configuration to an untrusted network. Non-local registry URLs must use HTTPS.

A successful first submission returns HTTP 201; a repeated submission for the same `sourceUrl` returns HTTP 200 and updates the existing record. Ingestion always sets the resource status to `DISCOVERED`; verification requires a separate process and evidence.

## Run API tests without Docker

From the repository root:

    mvn -f apps/api/pom.xml test

The test profile uses an in-memory H2 database with a schema and fixture separate from the PostgreSQL migration.

## Run crawler tests

From apps/crawler:

    py -3.14 -m venv .venv
    .\.venv\Scripts\Activate.ps1
    python -m pip install -r requirements-dev.txt
    $env:PYTHONPATH = "src"
    python -m pytest tests

Normalize the example A2A descriptor without sending it to the API:

    python -m agentverse_crawler.cli fixtures/a2a-agent-card.json --source-url https://agent.example.org/.well-known/agent-card.json

The crawler currently reads a local JSON descriptor, normalizes it and can optionally submit its metadata to the authenticated API. It does not fetch URLs from the network yet.

## Run the frontend without Docker

From apps/web:

    npm install
    npm run dev

The Vite dev server proxies API requests to http://localhost:8080, so start PostgreSQL and the API as well.

## First milestone limitations

- Search is basic PostgreSQL substring matching. The OpenSearch-backed relevance and semantic retrieval path comes later.
- Demo records are examples and deliberately have no live endpoint.
- There is no anonymous/public ingestion endpoint. The internal write endpoint requires a configured shared secret.
- Crawler network fetching, source scheduling, deduplication against a live global index, and discovery adapters are not implemented yet.
- Agent Browser connectivity, provider OAuth, credential vaulting, and tool invocation are out of scope for this slice.
- Do not expose the development Compose configuration to an untrusted network.

## Agent Browser governance control plane

The first governance API increment stores short-lived browser sessions, explicit permission scopes, consent timestamps and append-only audit events. It does not execute remote agents or tools.

The API requires both:
- `AGENTVERSE_BROWSER_GATEWAY_SECRET`: a random secret of at least 32 bytes, configured only on the API and trusted gateway.
- `X-AgentVerse-Principal`: a stable user identity asserted by that trusted gateway after authenticating the user.

The principal header is **not authentication by itself**. Never let a browser, public reverse proxy or untrusted client set this header directly. The current shared-secret boundary is an integration seam, not a substitute for OIDC, a production gateway, or per-user authorization. Do not expose these endpoints publicly until those components exist and are independently reviewed.

Set the secret in PowerShell before starting Compose:

    $env:AGENTVERSE_BROWSER_GATEWAY_SECRET = "replace-with-a-different-long-random-secret"
    docker compose up --build

Endpoints:
- `POST /api/v1/browser/sessions` — create a short-lived session for an independently VERIFIED resource, with 1–20 explicit scopes and a 5–60 minute TTL.
- `GET /api/v1/browser/sessions/{id}` — read a session belonging to the authenticated principal.
- `POST /api/v1/browser/sessions/{id}/consent` — record explicit consent by that same principal.
- `POST /api/v1/browser/sessions/{id}/revoke` — revoke the session.

Every state transition writes an audit event. The database migration prevents audit-row updates and deletes. Session creation fails closed for resources that have not been independently marked VERIFIED. The ingestion API always writes DISCOVERED and cannot promote a resource to VERIFIED.

**Execution remains disabled.** A consented session is not an execution token. A later milestone must add OIDC-backed identity, protocol compatibility evidence, a permission policy engine, isolated execution, secret management, rate limits and dedicated security tests before any invocation endpoint is introduced.
