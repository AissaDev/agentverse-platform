# AgentVerse crawler core

This milestone normalizes **local JSON descriptors** into the common AgentVerse resource model. It can optionally submit the normalized record to the authenticated AgentVerse ingestion API. It does not yet crawl arbitrary URLs or execute MCP tools/agents.

Supported descriptor shapes:
- A2A Agent Card-like JSON (name, url, skills)
- MCP runtime/registry metadata (tools, packages, or remotes)
- OpenAPI JSON (openapi/swagger, info, paths)

## Local setup (Windows PowerShell)

    py -3.14 -m venv .venv
    .\.venv\Scripts\Activate.ps1
    python -m pip install -r requirements-dev.txt
    $env:PYTHONPATH = "src"
    python -m pytest tests

Normalize a local A2A descriptor and print the normalized JSON:

    python -m agentverse_crawler.cli fixtures/a2a-agent-card.json --source-url https://agent.example.org/.well-known/agent-card.json

To submit it to a local AgentVerse API, configure the same secret for Docker Compose and the CLI process:

    $env:AGENTVERSE_INGESTION_API_KEY = "replace-with-a-long-random-secret"
    docker compose up --build

In another PowerShell session, set the same environment variable and submit:

    $env:AGENTVERSE_INGESTION_API_KEY = "replace-with-a-long-random-secret"
    $env:PYTHONPATH = "src"
    python -m agentverse_crawler.cli fixtures/a2a-agent-card.json --source-url https://agent.example.org/.well-known/agent-card.json --api-url http://localhost:8080/api/v1/ingestion/resources

Use a randomly generated secret of at least 32 bytes. The API key is sent in the `X-AgentVerse-Ingestion-Key` header, not in the URL or command arguments. The API ingestion endpoint is disabled when `AGENTVERSE_INGESTION_API_KEY` is empty. The crawler CLI accepts HTTPS registry URLs, with loopback HTTP allowed for local development. It does not follow redirects when submitting credentials.

## Ingestion behavior

- The API validates resource identifiers, types, protocols, metadata lengths and HTTP(S) URLs.
- The API rejects obvious local/private URL targets as a metadata safeguard. It does not fetch those URLs.
- Repeated submissions for the same `sourceUrl` update the existing registry record rather than creating duplicates.
- New records are always stored with `DISCOVERED` status. An ingestion caller cannot mark a resource as verified.
- The ingestion endpoint is intended for the trusted crawler pipeline, not anonymous public writes.

## Security boundary

The normalizer validates descriptor URL syntax and rejects obvious local/private literal addresses. This is metadata validation, not a network-fetch security boundary. A future fetcher must validate DNS answers, block private/reserved ranges, re-check redirects and connection-time destinations, enforce timeouts/size/domain budgets, and respect applicable source rules. No network fetching is implemented in this milestone.
