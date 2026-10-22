# Contributing to AgentVerse

Thank you for contributing. All feature work must be reviewable and testable before it reaches `main`.

## Workflow

1. Inspect the repository state and related architecture decisions before changing code.
2. Open or update an issue when scope, acceptance criteria, or significant trade-offs need discussion.
3. Create a short-lived branch from the latest `main`.
4. Implement the smallest coherent change. Update tests and documentation alongside behavior changes.
5. Run the relevant formatter, linter, tests, and production build. Record commands and outcomes in the PR.
6. Review the diff for security, data handling, dependency, migration, and compatibility issues.
7. Open a pull request against `main`; do not push feature implementation commits directly to `main`.
8. Address review feedback and keep the PR focused. The maintainer decides when to merge.

## Branch naming

Use:
- `feat/<short-description>` for features
- `fix/<short-description>` for bug fixes
- `docs/<short-description>` for documentation
- `chore/<short-description>` for maintenance
- `test/<short-description>` for test-only work

Use short-lived branches and PRs. Do not create permanent `develop`, `release`, or `hotfix` branches until the release cadence makes them necessary.

## Commit messages

Use a concise conventional format, for example:
- `feat(search): add resource search endpoint`
- `fix(crawler): reject private-address redirects`
- `docs(architecture): clarify registry lifecycle`
- `test(parser): cover malformed agent cards`

## Pull request requirements

A PR should include:
- Problem and intended outcome
- Summary of implementation
- Tests and exact commands executed
- Risks, security implications, and migration notes
- Configuration changes and local testing steps, when applicable
- Screenshots or short recordings for UI changes when useful

Do not claim tests passed unless they were actually run. If execution is not available, say so and leave the check for CI/local validation.

## Security and crawling

- Never commit secrets, tokens, private customer data, or real patient data.
- Treat all remote descriptors and page content as untrusted input.
- Never execute discovered tools/agents as part of indexing.
- Validate remote URLs and redirects against SSRF protections.
- Respect source terms, access controls, robots directives where applicable, rate limits, and takedown requests.
- Add tests for security-sensitive URL, parser, authentication, and authorization logic.
