# ADR-0001: Initial technology stack

- **Status:** Proposed
- **Date:** 2026-10-23
- **Decision owners:** Project maintainers
- **Related:** [Technology stack](../architecture/TECH_STACK.md), [MVP scope](../architecture/MVP_SCOPE.md)

## Context

AgentVerse needs a searchable registry of heterogeneous resources, a respectful crawler/ingestion pipeline, an API used by both humans and agents, and a React-based search/browser UI. The initial system must be locally testable and maintainable by a small team while preserving a path to scale.

## Decision

- Java 25 LTS + Spring Boot 4.1.x for the core Discovery API and registry.
- Maven Wrapper for reproducible JVM builds.
- PostgreSQL 18.x as the canonical relational data store.
- OpenSearch 3.x as a rebuildable search projection for text, facets, ranking and later vector/hybrid retrieval.
- Python 3.13.x + Scrapy-based worker for discovery and parsing; Celery + RabbitMQ for asynchronous ingestion/re-crawl jobs.
- React 19.3+ + TypeScript + Vite for the web UI, with React Router, TanStack Query and Tailwind CSS.
- Docker Compose for local dependencies; GitHub Actions for CI.
- REST/JSON and OpenAPI for our own API; adapters rather than a proprietary protocol for ARD, MCP, A2A and third-party API descriptions.
- Begin with a modular backend deployment and a separate crawler worker. Do not split every domain into a separate deployable yet.

## Why this approach

- The user-facing and API product benefits from the Java/Spring ecosystem and explicit contracts.
- Crawling benefits from Python's mature document parsing and crawling ecosystem and must be isolated from user-facing request latency.
- A relational source of truth is a good fit for identity, provenance, publication status and lifecycle; a dedicated search engine is a better fit for ranking and hybrid retrieval.
- Standards adapters limit protocol lock-in and let us evolve support incrementally.
- Docker Compose gives a repeatable local test experience without requiring Kubernetes for the first milestone.

## Alternatives considered

### Everything in Spring Boot

Rejected for the initial crawler because crawling/parsing tooling and experimentation are stronger in Python. The API and registry remain in Java to keep the primary application cohesive.

### Everything in Python

Not selected because Java/Spring is a good fit for the long-lived enterprise API and is the project's preferred core development ecosystem. A Python-only proof of concept remains viable if the team later prioritizes speed over the chosen split.

### PostgreSQL only for search

Potentially simpler at very small scale, but not chosen as the initial target because a universal discovery engine will need search-specific ranking, facets and a future hybrid/vector path. PostgreSQL remains the source of truth; OpenSearch data must be rebuildable.

### Microservices, Kafka and Kubernetes immediately

Deferred to avoid operational overhead before load, ownership, and failure-isolation requirements are measurable.

## Consequences

Positive:
- Clear separation between canonical data, crawling, indexing, and query APIs.
- Dedicated search capabilities and language-appropriate crawling tools.
- Local integration tests can use containers.

Trade-offs:
- Several runtimes and containers increase local resource requirements.
- Index synchronization, retries and schema evolution must be designed deliberately.
- Exact patch versions and compatible dependency combinations must be pinned and validated in code PRs.
- The split introduces operational complexity; do not create more services until there is evidence to justify them.

## Revisit triggers

Review this decision when:
- The local Docker Compose footprint blocks contributors.
- Crawling throughput or source rate limits require a different queue/concurrency model.
- Search relevance or index volume requires a separate embedding pipeline or different index design.
- Independent deployment/scaling boundaries emerge from measured production behavior.
