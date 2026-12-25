package io.agentverse.api.browser;

import java.util.List;

public record BrowserConsentRequest(
        String actionSummary,
        List<String> dataCategories,
        List<String> permissions,
        String policyVersion,
        String decision
) {
}
