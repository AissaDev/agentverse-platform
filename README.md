# AgentVerse

<p align="center">
  <strong>The open discovery and trust layer for the agentic ecosystem.</strong><br/>
  Discover agents, inspect capabilities and provenance, and govern how compatible tools are accessed.
</p>

<p align="center">
  <a href="https://github.com/AissaDev/agentverse-platform/actions/workflows/ci.yml"><img src="https://github.com/AissaDev/agentverse-platform/actions/workflows/ci.yml/badge.svg?branch=main" alt="CI status" /></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-GPL--3.0-blue.svg" alt="GPL-3.0 license" /></a>
  <img src="https://img.shields.io/badge/status-early%20development-orange" alt="Early development" />
</p>

**AgentVerse** is an open-source platform for discovering, indexing and evaluating AI agents, MCP servers, APIs and agentic resources. It aims to provide a neutral discovery registry and, progressively, a secure workspace for interacting with compatible resources.

> **Project status:** early development. The current runnable slice provides a searchable discovery API and first web interface, authenticated metadata ingestion, and an initial Agent Browser governance control plane. This is not a production security product and does not execute remote agents or tools.

## Why AgentVerse?

The agent ecosystem is distributed across frameworks, registries, repositories, MCP servers and APIs. Finding a useful resource is only part of the problem: users also need to understand where it came from, what it declares, what has been observed or tested, which permissions it requests, and whether it is compatible with a controlled client.

AgentVerse is being built around that distinction:

- **Discoverability:** searchable descriptions and capabilities across supported ecosystems.
- **Provenance:** retain where a resource was found and what its publisher declares.
- **Evidence-based trust:** separate publisher identity, observed availability, protocol checks and independent verification evidence.
- **Governed interaction:** discovery never grants permission to call a tool; sensitive actions require authorization and auditable decisions.
- **Open ecosystem:** build in public with clear interfaces, contribution rules and security boundaries.

## Product areas

| Area | Purpose | Status |
| --- | --- | --- |
| Universal Agent Search | Search agents, MCP servers and APIs by capability | Initial web/API slice |
| Discovery Crawler | Discover public descriptors and normalize metadata | Local descriptor normalizer; network fetching not implemented |
| Agent Registry | Canonical identity, provenance, lifecycle and evidence | Initial PostgreSQL read model |
| Discovery API | Versioned REST/JSON search and details | Initial read API |
| Authenticated ingestion | Submit normalized metadata to the registry | Available; shared secret required |
| Agent Browser governance | Sessions, scoped permissions, explicit consent and audit | Initial control-plane increment; trusted gateway required; execution disabled |
| Agent Store | Publisher onboarding, publication and later distribution | Planned |
| Agent Browser | Isolated interaction client for supported protocols | Prototype/reference design; no remote invocation |
| AgentVerse Mobile | Mobile discovery and resource hand-off | Product design only |
| Agent Browser Mobile | Companion secure client | Product design only |
| Multi-agent orchestration | Human-governed composition of agent capabilities | Prototype/reference design |

## Architecture at a glance

```text
Public sources / repositories / descriptors
                  |
                  v
       Discovery & normalization
       (untrusted metadata only)
                  |
                  v
        Canonical Agent Registry
             PostgreSQL
                  |
          +-------+--------+
          |                |
          v                v
     Discovery API    Search projection
                      (OpenSearch planned)
          |
          v
   AgentVerse Web / Mobile
          |
          v
   Agent Browser (planned)
   compatibility -> identity -> permissions
   consent -> execution -> audit
```

A discovered descriptor is **data, never an instruction**. The crawler must not execute a discovered agent or tool. Public metadata must never contain credentials, tokens or private customer data.

## Security model

1. Treat descriptors, pages, manifests and tool schemas as untrusted input.
2. Keep discovery, declared metadata, observed status and verification evidence separate.
3. Do not equate publisher identity with resource safety or protocol correctness.
4. Never execute agents or tools during crawling or indexing.
5. Apply strict SSRF controls before any future network fetch: DNS and address validation, redirect re-validation, connection-time destination checks, bounded timeouts/bytes/concurrency and domain budgets.
6. Do not place secrets in resource metadata, search indexes, deep links, logs or URLs.
7. Require explicit, scoped user authorization before consequential tool calls.
8. Record auditable decisions and access events while minimizing sensitive payloads.

See [Security policy](SECURITY.md) for reporting and handling vulnerabilities.

## Quick start

Requirements: Docker Desktop with Compose, or the component-specific runtimes listed in [docs/DEVELOPMENT.md](docs/DEVELOPMENT.md).

```bash
git clone https://github.com/AissaDev/agentverse-platform.git
cd agentverse-platform
docker compose up --build
```

Open the web UI at http://localhost:5173. The API is available at http://localhost:8080/api/v1/resources and its health endpoint at http://localhost:8080/actuator/health.

The seed catalogue contains synthetic demo records. They are not live agents or external integrations. Read [development notes](docs/DEVELOPMENT.md) before exposing any service outside localhost.

## Development

- [Contribution guide](CONTRIBUTING.md)
- [Security policy](SECURITY.md)
- [Development setup and test commands](docs/DEVELOPMENT.md)
- [Technology stack](docs/architecture/TECH_STACK.md)
- [MVP scope](docs/architecture/MVP_SCOPE.md)
- [Mobile experience](docs/architecture/MOBILE_EXPERIENCE.md)
- [Architecture decisions](docs/decisions/)

All feature work should use a short-lived branch and a pull request into `main`. CI is expected to run API tests, crawler tests, frontend build and container validation.

## Roadmap

1. Review and merge hardened authenticated metadata ingestion.
2. Build the first proper Agent Browser session model: resource compatibility, identity and scoped permission records, explicit consent, and append-only audit events. Initially keep execution disabled.
3. Add source-adapter abstractions and a fetcher only after a dedicated SSRF design and test suite.
4. Connect an OpenSearch projection and reconciliation/rebuild path.
5. Add publisher lifecycle and public write/publish workflows.
6. Develop mobile clients and multi-agent orchestration as separate, independently reviewable workstreams.

## Contributing

Issues, design feedback, documentation improvements and code contributions are welcome. Please read [CONTRIBUTING.md](CONTRIBUTING.md) and follow the security rules. For security-sensitive reports, use the private reporting process described in [SECURITY.md](SECURITY.md).

## License

AgentVerse is distributed under the **GNU General Public License v3.0 or later**. See [LICENSE](LICENSE). Third-party dependencies and separately licensed assets remain subject to their own licenses.
