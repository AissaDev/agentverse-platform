# ADR-0001: Initial technology stack

- **Status:** Accepted for MVP baseline
- **Date:** 2026-10-23
- **Decision owners:** Project maintainers
- **Related:** [Technology stack](../architecture/TECH_STACK.md), [MVP scope](../architecture/MVP_SCOPE.md)

## Context

AgentVerse needs a searchable registry of heterogeneous resources, a respectful crawler/ingestion pipeline, an API used by both humans and agents, and a React-based search/browser UI. The initial system must be locally testable and maintainable by a small team while preserving a path to scale.

## Decision

- Java 25 LTS + Spring Boot 4.1.1 for the core API and registry.
- Maven 3.9+ for the API build; add a checked-in Maven Wrapper in a follow-up tooling PR.
- PostgreSQL 18.6 as the canonical relational store.
- OpenSearch 3.9.0 as a rebuildable search projection for text, facets, ranking and later hybrid retrieval.
- Python 3.14 + Scrapy 2.19.0 for discovery parsing and, in a later phase, crawling.
- React 19.3.1 + TypeScript 5.9.3 + Vite 8.3.5 for the web UI.
- Node.js 24 LTS for frontend development and CI.
- Docker Compose for local dependencies; GitHub Actions for CI.
- REST/JSON and OpenAPI for our API; adapters rather than a proprietary protocol for ARD, MCP, A2A and third-party API descriptions.
- Begin with a modular backend deployment and a separate crawler worker. Do not split every domain into a separate deployable yet.

## Why this approach

- The API and registry benefit from the Java/Spring ecosystem and explicit contracts.
- Crawling benefits from Python's parsing ecosystem and must be isolated from user-facing request latency.
- A relational source of truth fits identity, provenance, publication status and lifecycle; a dedicated search engine better fits ranking and hybrid retrieval.
- Standards adapters limit protocol lock-in and allow support to evolve incrementally.
- Docker Compose gives a repeatable local test experience without requiring Kubernetes for the first milestone.

## Alternatives considered

### Everything in Spring Boot

Not selected for the initial crawler because crawling/parsing tooling and experimentation are strong in Python. The API and registry remain in Java.

### Everything in Python

Not selected because Java/Spring is a good fit for the long-lived enterprise API and is the preferred core ecosystem for this project.

### PostgreSQL only for search

Accepted for the initial vertical slice to keep it runnable and testable quickly. OpenSearch remains the intended search projection once ranking/facets are implemented; it must be rebuildable from PostgreSQL.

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
- A Maven Wrapper and frontend lockfile should be checked in before expecting reproducible host builds.
- The crawler must not fetch arbitrary URLs until DNS, redirect, connection-destination, timeout and size-limit defenses are in place.

## Revisit triggers

Review this decision when:
- The local Docker Compose footprint blocks contributors.
- Crawl throughput or source rate limits require a different queue/concurrency model.
- Search relevance or index volume requires a separate embedding pipeline or different index design.
- Independent deployment/scaling boundaries emerge from measured production behavior.
