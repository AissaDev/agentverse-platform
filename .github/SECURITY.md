# Security Policy

AgentVerse is an early-stage open-source project. Do not use it to process real patient records, production credentials, confidential documents or other sensitive data.

## Supported versions

Only the latest code on the `main` branch is currently maintained. There are no stable releases yet.

## Reporting a vulnerability

Please do not publish exploitable details in a public issue or pull request.

Use GitHub's **Report a vulnerability** flow on the repository's Security tab to contact maintainers privately. Include the affected commit/component, impact and prerequisites, and a minimal reproduction that does not access third-party data. Do not include secrets or personal data.

If private vulnerability reporting is unavailable, contact the repository owner via their GitHub profile and request a private reporting channel.

## Response expectations

This is a community project without a guaranteed response-time SLA. Maintainers will acknowledge reports when practical, assess severity, and coordinate fixes and disclosure with the reporter.

## Security boundaries

- Never execute discovered agents or tools during crawling.
- Treat external descriptors and web content as untrusted data.
- Parser validation is not proof that a network destination is safe.
- Any future crawler fetcher must prevent SSRF, DNS rebinding and redirect-based bypasses.
- Never store credentials or personal data in public registry metadata.
- Browser prototypes and mock consent screens are demonstrations only; they do not authenticate users, obtain legally effective consent or invoke remote services.
