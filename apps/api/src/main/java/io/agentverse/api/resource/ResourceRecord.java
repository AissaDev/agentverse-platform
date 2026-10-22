package io.agentverse.api.resource;

import java.util.List;

public record ResourceRecord(
        String id,
        String slug,
        String name,
        String description,
        String resourceType,
        String provider,
        String protocol,
        String homepageUrl,
        String endpointUrl,
        String sourceUrl,
        List<String> capabilities,
        String verificationStatus
) {
}
