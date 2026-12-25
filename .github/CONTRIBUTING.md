# Contributing to AgentVerse

Thank you for helping build an open discovery and trust layer for agentic software. Contributions of code, tests, documentation, threat models, accessibility improvements and protocol interoperability are welcome.

## Before opening a pull request

1. Read the README, relevant architecture decision records and [SECURITY.md](SECURITY.md).
2. Search existing issues and pull requests; open an issue for significant scope or design changes.
3. Keep changes small, focused and independently reviewable.
4. Add or update tests and documentation with behavioral changes.
5. Never include API keys, access tokens, private URLs, real personal data or production records.

## Development workflow

1. Branch from the latest `main`.
2. Use a short-lived branch named `feat/<name>`, `fix/<name>`, `docs/<name>`, `chore/<name>` or `test/<name>`.
3. Implement the smallest cohesive change.
4. Run relevant checks and record exact commands and results in the PR.
5. Review the diff for security, privacy, dependency and migration risks.
6. Open a pull request to `main`; do not push feature work directly to `main`.
7. Address review feedback before merge.

## Tests

See [docs/DEVELOPMENT.md](docs/DEVELOPMENT.md) for current commands. Do not claim tests passed unless you executed them or can link to the successful CI run for the exact commit.

## Security-sensitive development

- Treat external descriptors, tool schemas, agent cards and web pages as untrusted input.
- Discovery and indexing must never execute tools or agents.
- Parser checks are not a substitute for SSRF-safe network transport.
- Future fetchers must defend against private/reserved IPs, DNS rebinding, redirects, proxy configuration and connection-time destination changes.
- Require explicit, scoped authorization for consequential actions.
- Do not log secrets or unnecessary sensitive payloads.
- Add adversarial tests for authentication, authorization, input validation and network boundaries.

## Pull request checklist

- [ ] Scope and user-visible behavior are explained.
- [ ] Tests are added/updated and exact results are reported.
- [ ] Documentation and configuration examples are updated.
- [ ] No secrets, tokens, private information or real customer/patient data are included.
- [ ] Security and compatibility implications are documented.
- [ ] Screenshots are included for significant UI changes where useful.

By contributing, you agree that your contributions are submitted under the repository's GNU GPL v3.0-or-later license, unless a file or contribution is explicitly marked otherwise and the maintainers have agreed to that exception.
