package io.agentverse.api.browser;

import java.time.OffsetDateTime;
import java.util.List;

public record BrowserConsentResponse(
        String sessionId,
        String state,
        String consentDecisionId,
        List<String> grantedPermissions,
        OffsetDateTime decidedAt,
        OffsetDateTime expiresAt
) {
}
