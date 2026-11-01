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
