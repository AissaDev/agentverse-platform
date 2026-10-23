# AgentVerse Platform

**Universal discovery and interaction platform for AI agents, MCP tools, APIs, and agentic resources.**

AgentVerse combines a cross-ecosystem discovery engine with an Agent Store and an Agent Browser. The crawler finds publicly discoverable resources; the registry normalizes descriptions and provenance; the search engine helps people and compatible agents discover them; the browser workspace is a planned secure client for supported interfaces.

## Product areas

- **Universal Agent Search** — keyword and natural-language discovery across supported sources.
- **Discovery Crawler** — incremental discovery of public catalogues, descriptors, documentation and repositories.
- **Agent Registry** — canonical resource identity, capabilities, provenance, lifecycle and verification evidence.
- **Discovery API** — versioned REST/JSON search and resource-detail API.
- **Agent Store** — publication, discovery, and later distribution/commercialization of third-party agents and tools.
- **Agent Browser** — secure interaction workspace for compatible agent and tool protocols; not a Chromium replacement.
- **Mobile AgentVerse** — planned marketplace-style experience for discovering agents on phones, opening compatible resources in AgentVerse, or installing a publisher's official app when available.

## Initial technology baseline

- Java 25 LTS + Spring Boot 4.1.1 for the core API and registry.
- PostgreSQL 18.6 as the source of truth; OpenSearch 3.9.0 is included as an optional local service for the planned search projection.
- Python 3.14 + Scrapy 2.19.0 for descriptor normalization and future crawling.
- React 19.3.1 + TypeScript 5.9.3 + Vite 8.3.5; Node.js 24 LTS.
- Docker Compose for local development; GitHub Actions for CI.

The technology for the future native/cross-platform mobile client has not been chosen yet.

## Architecture and decisions

- [Technology stack](docs/architecture/TECH_STACK.md)
- [MVP scope and acceptance criteria](docs/architecture/MVP_SCOPE.md)
- [Mobile experience and app-launch decision](docs/architecture/MOBILE_EXPERIENCE.md)
- [ADR-0001: Initial technology stack](docs/decisions/ADR-0001-technology-stack.md)
- [Contribution workflow](CONTRIBUTING.md)
- [Local development guide](docs/DEVELOPMENT.md)

## Quick start

Run the initial API, PostgreSQL database and web UI using Docker Desktop:

    docker compose up --build

Open http://localhost:5173. The API is available at http://localhost:8080/api/v1/resources, with health at http://localhost:8080/actuator/health.

This initial slice includes three clearly-labelled demo resources. They are not live agents, MCP servers, or external API integrations. See [Local development](docs/DEVELOPMENT.md) for individual component commands, tests, and limitations.

## Security principles

- A discovered descriptor is untrusted data, never an instruction to execute.
- Crawling does not execute discovered agents or tools.
- Crawling respects access controls, applicable robots directives, terms, and rate limits.
- Any future remote fetcher must defend against SSRF, including DNS rebinding, redirects and connection-time destination changes.
- Secrets and private data are never placed in public resource metadata.
- A listed resource is not automatically a verified or callable resource.
- Mobile app links and publisher identity must be verified before presenting an app as official.

## Development status

The initial runnable vertical slice contains a read-only resource search API backed by PostgreSQL, a descriptor normalizer with fixture tests, and the first React search UI. The live network crawler, OpenSearch query adapter, publication write API, Agent Store commerce, mobile app, and Agent Browser connection flows remain to be implemented.

All feature work goes through a short-lived branch and pull request targeting the main branch. The maintainer reviews and tests before merge. See [CONTRIBUTING.md](CONTRIBUTING.md).
