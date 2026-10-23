# Mobile AgentVerse experience

**Status:** Product direction accepted; implementation is a later milestone  
**Date:** 2026-10-23

## Product decision

AgentVerse must be designed as a cross-platform product, not only a desktop website. The mobile experience should feel familiar to users of an app marketplace: browse categories, search by capability, inspect an agent/tool profile, understand compatibility and trust signals, and choose the most appropriate next action.

The mobile product has two connected jobs:
1. **Discovery/storefront:** find public agents, MCP tools, APIs and their publisher apps.
2. **Access/interaction:** launch the publisher's official app when available, or use an AgentVerse-compatible client when the resource can be accessed through a supported protocol.

A catalogue listing does not imply that an agent has a mobile app, is currently online, or can be used without authentication.

## Action resolver for each resource

The primary action is determined by verified metadata and client capabilities, not by one hard-coded button for every result.

| Condition | Recommended mobile action |
|---|---|
| A verified publisher app is listed for the user's platform | **Install app** linking to the official Apple App Store or Google Play listing. |
| A publisher app is known and already installed, and has a verified deep link/app link | **Open app** through that verified link. If unavailable, fall back to the official store listing or publisher web page. |
| No native app is listed, but the resource is compatible with the AgentVerse Browser/client | **Open in AgentVerse** when available; otherwise **Get AgentVerse** to install the mobile app that contains the browser/client experience. |
| The resource exposes MCP tools that the AgentVerse client can safely use | **Use tools in AgentVerse** after required connection setup and user authorization; do not equate indexing with permission to call them. |
| The resource requires a provider-specific client or unsupported protocol | **Visit provider** or **View connection requirements**; do not promise an in-app conversation. |
| Metadata or app provenance is unverified | Show the source and unverified status; never present it as an official app install. |

Use store URLs, package/bundle identifiers, and deep links only when sourced from the publisher or a trusted official store and validated. Prefer operating-system-supported App Links / Universal Links. Do not download or sideload arbitrary APKs, binaries, or profiles as the default path.

## One app first, modular client architecture

Initial product direction: offer one AgentVerse mobile app containing search/storefront and the Agent Browser/client as a feature. This avoids asking users to install a second AgentVerse app just to use discovered resources. The architecture may allow a separately distributed browser app later, but the marketplace must not depend on that split.

Keep the current React website responsive for desktop and mobile browser use. At a later, separately scoped mobile milestone, select and build a native or cross-platform application that supports platform store links, verified deep links, secure account/session handling, and protocol connection flows. Reuse TypeScript-domain contracts where practical, without forcing web-only components into the native UI.

## Information to model

A resource may have zero, one, or several platform-specific app distributions. Model these separately from the remote agent/tool endpoint.

Suggested publisher-app metadata:
- resource identifier
- platform (iOS, Android, or Web)
- official store URL
- package or bundle identifier
- app homepage URL
- verified publisher reference
- deep-link template or supported universal/app-link metadata
- verification status
- last verified timestamp

Never treat deep-link templates or URLs obtained from untrusted descriptors as safe to launch without validation. App distribution metadata needs provenance, lifecycle status, and a clear distinction between publisher-declared and platform-verified claims.

## Mobile experience acceptance criteria

- The layout is responsive and usable with touch input, small viewports, screen readers and dynamic text.
- Resource details distinguish agent/tool protocol compatibility from the availability of a publisher mobile app.
- The main action is resolved from platform, app availability, protocol support and verification status.
- Official installation links are clearly attributed to the publisher/store; we do not claim to host third-party apps.
- If an official app is not available, users see a compatible AgentVerse access option only when the protocol is supported.
- If neither route is available, explain the limitation and provide the publisher's documented route.
- Authentication secrets are never obtained from the discovery index or included in public metadata.
- Potentially consequential tool calls require an explicit consent step and follow the provider's authorization rules.

## Scope boundary

The first web/API vertical slice remains unchanged. This document records the product direction for the mobile milestone; it does not claim that a mobile app, app-install detection, deep-link launch, or native Agent Browser has already been implemented.
