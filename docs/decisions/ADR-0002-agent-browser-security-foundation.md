# ADR-0002: Agent Browser security foundation

- **Status:** Accepted as the implementation baseline
- **Date:** 2026-12-25
- **Scope:** Agent Browser session, authorization, consent and audit boundaries

## Context

AgentVerse discovers third-party agents, MCP servers and APIs. Discovery metadata and protocol descriptors are untrusted claims. A resource being listed, recently observed, publisher-identified or protocol-compatible does not establish that it is safe to invoke.

The first Agent Browser milestone must establish enforceable security boundaries before any remote invocation is introduced. This decision defines the domain and lifecycle; it does not claim that runtime enforcement is already implemented.

## Decision

### 1. Separate the security concepts

- **Resource:** a catalogued external agent, server or API.
- **Compatibility assessment:** a versioned result stating which client/protocol features were checked and the evidence used.
- **Browser session:** a short-lived, revocable interaction context owned by an authenticated principal and bound to one resource.
- **Permission grant:** a narrowly scoped, time-bounded authorization for a named capability/action. Grants are not inherited from discovery or compatibility.
- **Consent decision:** an explicit human decision tied to the principal, resource, action summary, permission scope and policy version.
- **Audit event:** an append-only record of security-relevant decisions and state transitions.

### 2. Session lifecycle

The initial lifecycle is:

`CREATED -> ACTIVE -> REVOKED | EXPIRED | CLOSED`

Sessions must have an authenticated owner, a single resource binding, creation/expiry timestamps and a revocation state. Expired, revoked or closed sessions cannot be reactivated. A new session is required.

### 3. Authorization is deny-by-default

Before a consequential action can be considered, the enforcement layer must verify all of the following:

1. The principal is authenticated and is the session owner (or has an explicitly delegated role).
2. The session is active, unexpired and not revoked.
3. The resource and capability match the session and compatibility assessment.
4. A permission grant exists for the exact action and required scope.
5. The grant is active and has not expired or been revoked.
6. A consent decision exists for the current action summary and scope where human approval is required.
7. Policy evaluation succeeds; any missing or unavailable check denies the action.

No wildcard permission is implied. Permission scopes must be explicit, minimal and understandable to a human. Read-only and state-changing actions are distinct scopes.

### 4. Consent must be meaningful

Consent is not a generic checkbox for an entire agent. The user must be shown the resource identity, action/capability, data categories to be shared, requested scope, duration and relevant risks. Consent must be bound to the exact action summary and policy version. A material change requires renewed consent.

### 5. Audit and privacy

Record session creation/closure/revocation, grant creation/revocation, policy outcomes, consent decisions and future invocation outcomes. Each event should include a stable event ID, timestamp, actor, resource/session references, event type, outcome and correlation ID.

Audit records are append-only at the application boundary. Do not store credentials, access tokens, raw secrets or unnecessary tool payloads in audit events. Define retention and access controls before production deployment. Tamper-evidence and external audit export are future hardening work.

### 6. Invocation remains disabled

The initial milestone is a security control plane only. It must not make outbound calls to discovered agents or MCP tools. Do not add a generic proxy or arbitrary URL execution endpoint. Remote invocation requires a separate threat model, SSRF-safe egress design, credential isolation, protocol-specific validation, resource limits, cancellation and dedicated security tests.

## Consequences

- Session, permission, consent and audit data have explicit ownership and lifecycle semantics.
- Every authorization decision can be explained and tested independently of a protocol adapter.
- The system has more explicit states and records than a simple boolean `authorized` flag; this is intentional.
- The first implementation may expose policy evaluation and lifecycle APIs without performing any external action.
- Production readiness still requires identity integration, database-level access controls, retention policy, operational monitoring and independent security review.

## Required tests for the implementation milestone

- A session cannot be used by a different principal.
- Expired, revoked and closed sessions are denied.
- A permission for one resource or action cannot authorize another.
- Missing, expired or revoked grants are denied.
- Consent bound to a different action summary or policy version is rejected.
- Policy evaluation failures deny access.
- Audit events are emitted for allow and deny decisions and cannot be modified through public APIs.
- No code path in the milestone performs network invocation.
