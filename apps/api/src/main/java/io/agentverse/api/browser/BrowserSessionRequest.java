package io.agentverse.api.browser;

import java.util.List;

public record BrowserSessionRequest(
        String resourceId,
        List<String> permissions,
        Integer ttlMinutes
) {
}
