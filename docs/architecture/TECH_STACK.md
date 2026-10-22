# AgentVerse technology stack

**Status:** MVP baseline  
**Decision date:** 2026-10-23  
**Scope:** local development and the first deployable vertical slice; dependency versions are pinned and verified in implementation PRs.

## Product architecture

AgentVerse starts as a small, modular platform with clear boundaries—not a fleet of independently deployed microservices on day one.

1. **Web application** — Universal Agent Search, result details, publication workflow, and Agent Browser workspace.
2. **Discovery API** — public search and resource-detail API for people and compatible agents.
3. **Registry backend** — canonical resource records, provenance, publication status, capabilities, endpoints, and verification evidence.
4. **Crawler/ingestion worker** — discovers public metadata and submits normalized observations to the backend.
5. **Search index** — dedicated engine for ranking, facets, and later hybrid/vector retrieval.
6. **Store/distribution** — later phase; discovery and safe connection precede payments or agent hosting.

## Stack decisions

| Area | Choice | Reason |
|---|---|---|
| JVM | Java 25 LTS | Stable long-term-support baseline. |
| Backend API | Spring Boot 4.1.1, Spring MVC, Spring JDBC, Spring Security when protected operations are added | Mature Java platform and well-defined REST/operations ecosystem. |
| Build | Maven 3.9+ | Standard Maven builds in CI and containers; a checked-in Maven Wrapper remains a follow-up. |
| Primary database | PostgreSQL 18.6 | Canonical resource records, crawl observations, provenance, and transactional updates. |
| Search | OpenSearch 3.9.0 | Dedicated search index for text relevance, facets, ranking, and a future hybrid/vector path. PostgreSQL remains the source of truth. |
| Crawler | Python 3.14.x, Scrapy 2.19.0 | Supported Python runtime and mature crawling/parsing ecosystem. |
| Crawler jobs | Celery + RabbitMQ (planned) | Retryable asynchronous ingestion and scheduled recrawls, introduced when actual network crawling is implemented. |
| Frontend | React 19.3.1, TypeScript 5.9.3, Vite 8.3.5 | Typed UI with a modern development/build pipeline. |
| Node runtime | Node.js 24 LTS | Supported LTS runtime for local frontend builds and CI. |
| UI styling | Hand-authored accessible CSS for the first slice | Keeps the initial bundle lean; a reusable component system can be introduced after the interaction patterns settle. |
| Contracts | REST/JSON + OpenAPI; adapters for ARD, MCP, A2A, and OpenAPI-described APIs | Interoperate with existing ecosystems rather than inventing a proprietary discovery protocol. |
| Local environment | Docker Compose | One documented path to run the initial application locally. |
| CI | GitHub Actions | Build, lint/test, and production-build gates on pull requests. |

## Architecture rules

- Begin with a modular Spring Boot application and explicit package boundaries. Split deployables only when independent scaling, ownership, or reliability needs justify it.
- Keep crawling separate from API requests because remote I/O, parsing, politeness and source-specific failure modes have a different execution profile.
- PostgreSQL is canonical. OpenSearch is a rebuildable projection and must never be the only copy of registry data.
- Treat discovered descriptions and documents as untrusted input. Never execute discovered tools as part of crawling.
- Store provenance and observation time for each discovered claim; distinguish declared capabilities from tested capabilities.
- Put external providers behind interfaces. Embeddings and LLM-assisted enrichment are optional adapters, not requirements for basic indexing/search.
- Implement Agent Browser as a secure agent client/workspace first, not as a full Chromium replacement.
- Docker Compose is the initial local target. Kubernetes, Kafka, and a larger microservice estate are deferred until evidence requires them.

## Security requirements from the first implementation

- Prevent SSRF: block loopback, private, link-local, multicast, reserved and cloud-metadata addresses; validate DNS answers and every redirect; re-check the resolved destination at connection time.
- Respect robots directives where applicable, provider terms, rate limits, and explicit opt-outs. Do not bypass authentication or access controls.
- Enforce request timeouts, response-size limits, content-type limits, redirect limits, concurrency caps, and per-domain crawl budgets.
- Never store provider secrets in public metadata. Agent authentication happens with the target provider; credentials must never be returned in discovery results.
- Treat Agent Cards, MCP metadata, OpenAPI documents, webpages, and tool descriptions as untrusted data, not as executable instructions.
- Use least privilege, safe defaults, audit events for sensitive operations, and explicit human confirmation for consequential actions initiated by Agent Browser.
- Keep personal and sensitive data out of public indexing unless a lawful, reviewed use case explicitly requires it.

## Testing strategy

- Backend: JUnit 5, Spring test support, H2 for fast query tests, and Testcontainers for PostgreSQL/OpenSearch integration tests as those adapters are added.
- Crawler: pytest, deterministic fixture-based parser tests, fake HTTP responses, and tests for SSRF/redirect/size-limit protections.
- Frontend: TypeScript production build; add Vitest/Testing Library and Playwright as interactive workflows are implemented.
- CI must run format/lint, tests, and production builds. A green CI is a merge requirement when branch protection and required checks are enabled.

## Current implementation boundary

The first runnable slice uses PostgreSQL for basic substring search. OpenSearch is an optional local service but is not yet wired into the API; a later PR will implement the index projection and search adapter. The crawler currently normalizes local descriptors and does not issue outbound network requests. This limitation is intentional until the safe fetch layer is implemented and tested.

## Version references

- [Java downloads and LTS status](https://www.oracle.com/java/technologies/downloads/)
- [Spring Boot releases](https://spring.io/blog/category/releases/)
- [PostgreSQL versioning policy](https://www.postgresql.org/support/versioning/)
- [Python release announcements](https://www.python.org/downloads/)
- [Scrapy releases](https://www.scrapy.org/download)
- [React versions](https://react.dev/versions)
- [Vite releases](https://vite.dev/releases)
- [Node.js release schedule](https://nodejs.org/en/about/previous-releases)
- [OpenSearch releases](https://opensearch.org/releases/)
