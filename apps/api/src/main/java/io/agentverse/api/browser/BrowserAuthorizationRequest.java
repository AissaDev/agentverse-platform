package io.agentverse.api.browser;

import java.util.List;

public record BrowserAuthorizationRequest(
        String resourceId,
        String permission,
        String actionSummary,
        List<String> dataCategories,
        String policyVersion
) {
}
