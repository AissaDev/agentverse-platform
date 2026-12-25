package io.agentverse.api.browser;

import java.time.OffsetDateTime;
import java.util.List;

public record BrowserSessionResponse(
        String id,
        String resourceId,
        String state,
        List<String> permissions,
        OffsetDateTime createdAt,
        OffsetDateTime expiresAt,
        OffsetDateTime consentedAt
) {
}
