package io.agentverse.api.resource;

import java.util.List;

public record ResourcePage(
        List<ResourceRecord> content,
        int page,
        int size,
        long totalElements,
        int totalPages
) {
}
