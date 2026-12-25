package io.agentverse.api.browser;

public record BrowserAuthorizationResponse(
        boolean allowed,
        String reason,
        String grantId,
        String sessionId
) {
}
