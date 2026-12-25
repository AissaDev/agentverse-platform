# ADR-0003: Agent Browser session governance boundary

- Status: Accepted implementation increment
- Date: 2026-12-25

## Context

Discovery metadata is untrusted and must never implicitly authorize a remote action. The Agent Browser needs a durable representation of a user-scoped session, narrowly requested permissions, explicit consent, expiry, revocation and an audit trail before protocol execution can be considered.

The current platform does not yet include an OIDC identity provider or a production trusted gateway.

## Decision

Introduce a fail-closed control-plane slice:
- Persist browser sessions with a principal, resource, explicit permission scopes, lifecycle state and short expiry.
- Permit session creation only for resources independently marked VERIFIED. Ingestion always writes DISCOVERED.
- Require a server-side gateway secret of at least 32 bytes for all governance endpoints.
- Accept the principal header only from a separately authenticated trusted gateway. The header alone is not an authentication mechanism.
- Require the same principal to record consent and revoke/read its own session.
- Persist lifecycle events in an append-only audit table; reject database UPDATE and DELETE operations.
- Do not introduce any agent/tool invocation endpoint.

## Implementation boundary

This increment persists a short-lived session, the principal asserted by a trusted gateway, requested scope identifiers, consent/revocation state and lifecycle audit events. It does not yet implement OIDC, a canonical permission-grant catalogue, action-specific consent context, or a policy enforcement engine. Those are mandatory follow-up work before any invocation is enabled.

## Consequences

This creates a persistence and API seam for later OIDC and gateway integration, but it is not production-ready authentication. The endpoints must not be exposed directly to browsers or untrusted networks. Until an OIDC-backed gateway, permission policy engine, protocol compatibility evidence, isolated runtime, secret handling and security tests are available, execution remains disabled.

A consented session is an auditable authorization record only; it is not an execution token.
