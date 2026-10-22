# AgentVerse technology stack

**Status:** Proposed baseline for MVP  
**Decision date:** 2026-10-23  
**Scope:** local development and first deployable vertical slice; exact patch versions must be pinned and validated in implementation PRs.

## Product architecture

AgentVerse starts as a small, modular platform with clear boundaries—not a fleet of independently deployed microservices on day one.

1. **Web application** — Universal Agent Search, result details, publishing workflow, and Agent Browser workspace.
2. **Discovery API** — public search and resource-detail API for people and compatible agents.
3. **Registry backend** — canonical resource records, provenance, publication status, capabilities, endpoints, and verification evidence.
4. **Crawler/ingestion worker** — discovers public metadata and submits normalized observations to the backend.
5. **Search index** — supports keyword ranking and, after baseline relevance is measured, hybrid/vector retrieval.
6. **Store/distribution** — later phase; discovery and safe connection precede payments or agent hosting.

## Stack decisions

| Area | Choice | Reason |
|---|---|---|
| JVM | Java 25 LTS | Current LTS line with a long support runway; pin an exact JDK distribution in local/CI setup. |
| Backend API | Spring Boot 4.1.x, Spring MVC, Spring Security, Bean Validation | Mature Java platform, clear REST contracts, security and operational features. |
| Build | Maven Wrapper | Reproducible builds without requiring a globally installed Maven. |
| Backend persistence | Spring Data JPA + Flyway | Explicit, versioned database migrations and maintainable persistence. |
| Primary database | PostgreSQL 18.x | Canonical records, crawl jobs, provenance, audit data, and transactional updates. |
| Search | OpenSearch 3.x | Dedicated search index for text relevance, facets, ranking, and a future hybrid/vector path. PostgreSQL remains the source of truth. |
| Crawler | Python 3.13.x, Scrapy, HTTPX, lxml/selectolax where appropriate | Python has a strong ecosystem for respectful web crawling, metadata extraction, and feed/registry adapters. |
| Crawler jobs | Celery + RabbitMQ | Retryable asynchronous ingestion and scheduled recrawls without coupling crawling latency to API requests. |
| Frontend | React 19.3+, TypeScript, Vite | Interactive search and agent workspace with a fast local development cycle. |
| Frontend routing/data | React Router + TanStack Query | Explicit navigation and server-state lifecycle. |
| UI | Tailwind CSS + accessible component primitives (shadcn/ui where suitable) | Consistent design system without locking business logic to a component kit. |
| Contracts | REST/JSON, OpenAPI; compatibility adapters for ARD, MCP, A2A, and OpenAPI-described APIs | Interoperate with existing ecosystems rather than inventing a proprietary discovery protocol. |
| Local environment | Docker Compose | One documented command to run the MVP dependencies locally. |
| CI | GitHub Actions | Build, lint, unit-test, and integration-test gates on pull requests. |

### Version policy

Use supported stable releases only. As of 2026-10-23, official sources list Java 25 as an LTS release, Spring Boot 4.1.1 as stable, React 19.3 as the latest React version, PostgreSQL 18.6 as the current minor release, Python 3.13.17 as a supported release, and OpenSearch 3.9.0 as the latest release. These are reference versions, not permission to skip compatibility testing. Pin exact versions in the implementation pull request, commit wrapper/lock files, and update them through reviewed dependency changes.

References:
- [Java 25 release (Oracle)](https://www.oracle.com/news/announcement/oracle-releases-java-25-2025-09-16/)
- [Spring Boot documentation](https://docs.spring.io/spring-boot/)
- [React versions](https://react.dev/versions)
- [PostgreSQL versioning policy](https://www.postgresql.org/support/versioning/)
- [Python release announcements](https://blog.python.org/)
- [OpenSearch release schedule](https://opensearch.org/releases/)

## Architectural rules

- Begin with a modular Spring Boot application and explicit module/package boundaries. Split deployables only when independent scaling, ownership, or reliability requirements justify it.
- Keep the crawler as a separate worker because untrusted network I/O, crawl scheduling, politeness, and parsing have a different execution profile from API requests.
- PostgreSQL is canonical. OpenSearch is a rebuildable projection and must never be the only copy of registry data.
- Treat discovered descriptions and documents as untrusted input. Never execute discovered tools as part of crawling.
- Store provenance and observation time for each discovered claim; distinguish declared capabilities from tested capabilities.
- Put external providers behind interfaces. Embedding generation and LLM-assisted enrichment are optional adapters, not required for basic indexing/search.
- Implement Agent Browser as a secure agent client/workspace first, not as a full Chromium replacement.
- Docker Compose is the initial deployment target. Kubernetes, Kafka, and a large microservice estate are explicitly deferred until evidence requires them.

## Security requirements from the first implementation

- Prevent SSRF: block loopback, private, link-local, multicast, reserved and cloud-metadata addresses; validate DNS results and every redirect; re-check the resolved destination at connection time.
- Respect robots directives where applicable, provider terms, rate limits, and explicit opt-outs. Do not bypass authentication or access controls.
- Enforce request timeouts, response-size limits, content-type limits, redirect limits, concurrency caps, and per-domain crawl budgets.
- Do not store provider secrets in public metadata. Agent authentication happens with the target provider; secret material must never be returned in discovery results.
- Treat Agent Cards, MCP metadata, OpenAPI documents, webpages, and tool descriptions as untrusted data, not as executable instructions.
- Use least privilege, safe defaults, audit events for sensitive operations, and explicit human confirmation for consequential actions initiated by Agent Browser.
- Keep personal and sensitive data out of public indexing unless a lawful, reviewed use case explicitly requires it.

## Testing strategy

- Backend: JUnit 5, Spring test support, Testcontainers for PostgreSQL/OpenSearch integration tests, and architecture-boundary tests.
- Crawler: pytest, deterministic fixture-based parser tests, fake HTTP responses, and tests for SSRF/redirect/size-limit protections.
- Frontend: Vitest, React Testing Library, and Playwright for selected end-to-end flows.
- CI must run formatting/lint, tests, and production builds. A green CI is a merge requirement when repository branch protection is enabled.
