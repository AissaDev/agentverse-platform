# MVP scope and delivery strategy

**Status:** Proposed baseline  
**Product:** AgentVerse Platform  
**Date:** 2026-10-23

## Product goal

Build a cross-ecosystem discovery engine that finds public AI agents, MCP servers/tools, API descriptions, skills, and other agentic resources; normalizes their metadata; makes them searchable by keyword and natural language; and exposes a stable API for people and agents.

The platform must distinguish discovering a resource from proving that it is callable. Indexing a page or descriptor does not establish that an interface is live, safe, authorized, or useful.

## MVP vertical slice

The first usable slice is intentionally narrow:

1. Collect a small, documented set of public sources and standards-based descriptors.
2. Parse descriptors into a normalized internal resource model with provenance and observation timestamps.
3. Store canonical records in PostgreSQL and publish searchable documents into OpenSearch.
4. Search resources with pagination, filters, and clear source/verification status.
5. Expose resource details through a versioned REST API documented by OpenAPI.
6. Run the stack locally through Docker Compose and verify it through automated CI.

## Product roadmap beyond the first vertical slice

AgentVerse is a cross-platform product. The future mobile experience should resemble a marketplace/store for discovering AI agents and tools, with an action chosen from verified resource metadata:

- Offer installation of the publisher's official iOS/Android app when it exists and the store listing is verified.
- Offer to open a resource in the AgentVerse client when its protocol and capabilities are supported.
- If the AgentVerse mobile app is not installed, direct the user to the official AgentVerse app listing.
- Where neither route is supported, show the provider's website or connection instructions rather than promising direct interaction.

Initial direction is a single AgentVerse mobile app containing search/storefront and the Agent Browser/client feature. A separate AgentVerse Browser app can be considered later if justified. Keep the web app responsive in the meantime. The native/cross-platform mobile technology decision is deferred to its own engineering milestone.

See [Mobile experience and app-launch decision](MOBILE_EXPERIENCE.md).

## Initial source adapters

Implement in this order, after the architecture PR is accepted:

1. Fixture adapter and parser contracts, so tests do not depend on live websites.
2. Public structured registry/API adapter(s), respecting the source's terms and limits.
3. ARD manifests/catalogues where publicly available.
4. MCP registry metadata and MCP server descriptors where available.
5. A2A Agent Cards and OpenAPI documents discovered from explicit, public links.
6. Carefully bounded HTML documentation crawling.
7. JavaScript-rendered pages only when necessary and permitted; use a browser automation runtime sparingly.

Every adapter must be independently testable, rate-limited, observable, and removable without corrupting canonical records.

## Not in the first MVP

- Claiming exhaustive global coverage.
- Calling discovered tools or executing agents during crawl.
- Bypassing authentication, paywalls, CAPTCHAs, robots directives, or provider restrictions.
- Purchasing goods, moving money, or performing other consequential actions.
- Hosting arbitrary third-party agents or running untrusted code.
- A complete Chromium-based browser replacement.
- Automatic public exposure of private or local-only agents.
- Marketplace payments, seller payouts, paid rankings, or subscription billing.
- Native mobile app distribution and deep-link launch; documented as a later product milestone.
- Mandatory LLM/embedding provider. Keyword search must work before semantic search is enabled.
- Kubernetes, Kafka, or a large microservice topology before load and reliability measurements justify them.

## Trust and resource lifecycle

Each record should keep distinct fields for:
- **Discovery evidence** — where and when the resource was found.
- **Declared metadata** — what the publisher/descriptor claims.
- **Observed status** — last crawl, HTTP/descriptor observation, and failure details.
- **Verification evidence** — exactly what test was performed, when, and with what outcome.
- **Access requirements** — protocol and authentication requirements, not credentials.
- **Lifecycle** — active, stale, unavailable, withdrawn, or quarantined.
- **Publisher app metadata** — official store links, platform, package/bundle identifier, deep-link support and verification provenance, when available.

Do not collapse these into a single "verified" badge.

## MVP acceptance criteria

- A clean clone can be built using the documented prerequisites and commands.
- CI validates backend, crawler, and frontend checks for each relevant component.
- Crawled content is treated as untrusted data and stored with provenance.
- Unsafe URLs and redirects are rejected before network access to blocked IP ranges.
- Parsers have fixture-based unit tests and do not need live third-party services to pass.
- Search results are deterministic for test fixtures, paginated, and expose resource type and source.
- A failed search-index update can be retried/rebuilt from PostgreSQL.
- README documents local startup, test commands, configuration, and known limitations.

