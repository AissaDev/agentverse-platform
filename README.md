# AgentVerse Platform

**Universal discovery and interaction platform for AI agents, MCP tools, APIs, and agentic resources.**

AgentVerse combines a cross-ecosystem discovery engine with an Agent Store and an Agent Browser. The crawler finds publicly discoverable resources; the registry normalizes their descriptions and provenance; the search engine helps people and compatible agents discover them; the browser workspace provides a secure client for supported interfaces.

## Product areas

- **Universal Agent Search** — keyword and natural-language discovery across supported sources.
- **Discovery Crawler** — respectful, incremental exploration of public catalogues, descriptors, documentation and repositories.
- **Agent Registry** — canonical resource identity, capabilities, provenance, lifecycle and verification evidence.
- **Discovery API** — versioned REST/JSON search and resource-detail API.
- **Agent Store** — voluntary publication and, in a later phase, distribution/commercialization.
- **Agent Browser** — secure interaction workspace for compatible agent and tool protocols; not a Chromium replacement.

## Initial technology baseline

- Java 25 LTS + Spring Boot 4.1.x + Maven Wrapper for the core API and registry.
- PostgreSQL 18.x as the source of truth.
- OpenSearch 3.x for search indexing and ranking.
- Python 3.13.x + Scrapy for the crawler; Celery + RabbitMQ for ingestion jobs.
- React 19.3+ + TypeScript + Vite for the frontend.
- Docker Compose for local development; GitHub Actions for CI.

The exact patch versions and dependency compatibility must be pinned and verified in implementation PRs.

## Architecture and decisions

- [Technology stack](docs/architecture/TECH_STACK.md)
- [MVP scope and acceptance criteria](docs/architecture/MVP_SCOPE.md)
- [ADR-0001: Initial technology stack](docs/decisions/ADR-0001-technology-stack.md)
- [Contribution workflow](CONTRIBUTING.md)

## Security principles

- A discovered descriptor is untrusted data, never an instruction to execute.
- Crawling does not execute discovered agents or tools.
- Crawling respects access controls, applicable robots directives, terms, and rate limits.
- Remote URL fetching must defend against SSRF, including redirects and DNS rebinding.
- Secrets and private data are never placed in public resource metadata.
- A listed resource is not automatically a verified or callable resource.

## Development status

The repository is in the architecture-baseline phase. Local run commands will be added with the first runnable vertical-slice PR. All feature work goes through a short-lived branch and a pull request targeting `main`; the maintainer reviews and tests before merge.

See [CONTRIBUTING.md](CONTRIBUTING.md) for the expected workflow.
