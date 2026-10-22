# AgentVerse crawler core

This first milestone normalizes **local JSON descriptors** into the common AgentVerse resource model. It does not yet crawl arbitrary URLs or execute MCP tools/agents.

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
    python -m agentverse_crawler.cli fixtures/a2a-agent-card.json --source-url https://agent.example.org/.well-known/agent-card.json

## Security boundary

The normalizer validates descriptor URL syntax and rejects obvious local/private literal addresses. This is metadata validation, not a network-fetch security boundary. A future fetcher must validate DNS answers, block private/reserved ranges, re-check redirects and connection-time destinations, enforce timeouts/size/domain budgets, and respect applicable source rules. No network fetching is implemented in this milestone.
