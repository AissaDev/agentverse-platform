# Mobile AgentVerse and Agent Browser experience

**Status:** Product direction accepted; mobile implementation is a later milestone  
**Date:** 2026-10-23

## Product decision

AgentVerse is a cross-platform product with two complementary mobile applications:

1. **AgentVerse Mobile** is the discovery and marketplace app. Users browse categories, search by capability, inspect agent/tool profiles, compare trust and compatibility signals, and choose how to access a resource.
2. **Agent Browser Mobile** is our dedicated mobile client for opening and interacting with agents and tools that it supports. It is also available as an independent app for users who want to open a compatible agent directly.

The apps should work together. From an AgentVerse resource page, a user can open the publisher's official app when one exists, or choose **Open with Agent Browser** for a resource that has no publisher app and is compatible with our client. The Agent Browser is not a general-purpose Chromium replacement and must not claim compatibility with every agent or protocol.

A catalogue listing does not imply that an agent has a mobile app, is online, is safe to call, or can be used without authentication.

## Mobile action resolver

The main action is resolved from the user's platform, verified app metadata, supported protocols, and the availability of the relevant client.

| Condition | Recommended action in AgentVerse Mobile |
|---|---|
| A verified publisher app exists for the user's platform | **Install publisher app** using its official Apple App Store or Google Play listing. |
| A verified publisher app is installed and has a verified app/deep link | **Open publisher app** using the verified link; otherwise fall back to its official store listing or website. |
| No publisher app exists, but Agent Browser supports the resource's protocol and capabilities | **Open with Agent Browser** when installed. |
| No publisher app exists, the resource is supported, but Agent Browser is not installed | **Install Agent Browser** using AgentVerse's official app listing. Resume/open the selected resource after installation only where the platform's supported link-handoff flow permits; otherwise ask the user to return to AgentVerse and tap Open with Agent Browser. |
| A resource exposes MCP tools supported by Agent Browser | **Use tools in Agent Browser** after connection setup and user authorization; do not misrepresent a tool server as necessarily being a conversational agent. |
| The resource requires a provider-specific client or unsupported protocol | **Visit provider** or **View connection requirements**; do not promise in-app interaction. |
| App provenance or resource compatibility is not verified | Display the uncertainty and source; do not present an app as official or promise it will work. |

Use store URLs, package/bundle identifiers, and app links only when sourced from the publisher or a trusted official store and validated. Prefer operating-system-supported Universal Links / Android App Links with domain association. A handoff should pass only a resource identifier or validated URL—not credentials, access tokens, or private user data. Do not download or sideload arbitrary APKs, binaries, or profiles.

## Responsibilities and integration between the two apps

### AgentVerse Mobile — discovery and marketplace

- Search and browse agents, MCP tools, APIs, skills, and other supported resources.
- Show resource capabilities, protocol support, provider identity, provenance, observed status, and verification evidence.
- Distinguish an official publisher app from Agent Browser compatibility.
- Resolve a clear primary action: open/install the publisher app, open/install Agent Browser, or visit the provider.
- Preserve the selected resource during hand-off when supported by verified app links; provide a safe fallback when automatic resumption is unavailable.

### Agent Browser Mobile — access and interaction

- Accept a selected resource from AgentVerse through a validated app/universal link or an explicit in-app import/open action.
- Check that the resource protocol and required capabilities are supported before offering a connection.
- Guide the user through provider-required authentication and authorization without retrieving credentials from the discovery index.
- Display what will be connected to and what permissions or tools are requested.
- Ask for explicit consent before consequential tool calls and record relevant audit events.
- Explain unsupported protocols or failed connections instead of implying that indexing means the agent is callable.

The two apps may share API contracts, resource models, authentication components, and selected TypeScript/domain code where appropriate, but they have distinct roles and may have separate platform app identifiers and store listings. The exact native/cross-platform frameworks and code-sharing strategy will be selected in a dedicated engineering milestone.

## Metadata to model

A resource may have zero, one, or several publisher app distributions. Keep these records separate from the remote agent/tool endpoint and from AgentVerse's own Agent Browser application.

Suggested publisher-app metadata:
- resource identifier
- platform (iOS, Android, or Web)
- official store URL
- package or bundle identifier
- publisher homepage and verified publisher reference
- verified deep-link / Universal Link / Android App Link metadata
- verification status and evidence
- last-verified timestamp

Suggested Agent Browser hand-off metadata:
- Agent Browser app's official store URL per platform
- official package/bundle identifier
- supported resource protocols and capability constraints
- verified app/universal-link domain and route format
- hand-off schema/version
- fallback behavior when the app is missing or the target cannot be resumed

Never launch deep-link templates or URLs obtained from untrusted descriptors without validation. Publisher-declared metadata must be distinguishable from platform-verified claims.

## Mobile experience acceptance criteria

- Both AgentVerse Mobile (discovery) and Agent Browser Mobile (interaction) are documented as companion mobile apps.
- Resource details clearly distinguish publisher app availability from Agent Browser protocol compatibility.
- Resources without a publisher app offer **Open with Agent Browser** only when the protocol and required capabilities are supported.
- When Agent Browser is absent, AgentVerse can link to the official Agent Browser store listing without sideloading or claiming that automatic post-install resumption always works.
- Verified publisher app links are attributed to the publisher/store; AgentVerse does not claim to host third-party apps.
- Unsupported resources show provider links or connection requirements rather than a false promise of direct interaction.
- Authentication secrets never come from the discovery index or public resource metadata.
- Potentially consequential tool calls require user consent and follow provider authorization rules.
- Mobile interfaces support touch interaction, small viewports, screen readers, and dynamic text.

## Scope boundary

The current web/API vertical slice remains unchanged. This document records the product direction for the two mobile apps; it does not claim that either app, app-store listing, app-install detection, deep-link hand-off, or native Agent Browser has already been implemented.
