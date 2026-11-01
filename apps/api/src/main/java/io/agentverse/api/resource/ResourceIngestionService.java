package io.agentverse.api.resource;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ResourceIngestionService {
    private final JdbcTemplate jdbcTemplate;
    private final ResourceSearchService resourceSearchService;
    private final ResourceIngestionValidator validator = new ResourceIngestionValidator();

    public ResourceIngestionService(JdbcTemplate jdbcTemplate, ResourceSearchService resourceSearchService) {
        this.jdbcTemplate = jdbcTemplate;
        this.resourceSearchService = resourceSearchService;
    }

    @Transactional
    public ResourceIngestionResult ingest(ResourceRecord submitted) {
        ResourceRecord resource = validator.validate(submitted);

        List<String> existingIds = jdbcTemplate.query(
                "SELECT id FROM agent_resource WHERE source_url = ?",
                (resultSet, rowNumber) -> resultSet.getString("id"),
                resource.sourceUrl()
        );
        boolean created = existingIds.isEmpty();
        String id = created ? resource.id() : existingIds.getFirst();

        if (created) {
            List<String> conflictingSources = jdbcTemplate.query(
                    "SELECT source_url FROM agent_resource WHERE id = ?",
                    (resultSet, rowNumber) -> resultSet.getString("source_url"),
                    id
            );
            if (!conflictingSources.isEmpty() && !conflictingSources.getFirst().equals(resource.sourceUrl())) {
                throw new IllegalArgumentException("resource id is already associated with a different source URL");
            }
        }

        String slug = uniqueSlug(resource.slug(), id, resource.sourceUrl());
        String capabilities = String.join("|", resource.capabilities());

        if (created) {
            jdbcTemplate.update("""
                    INSERT INTO agent_resource (
                        id, slug, name, description, resource_type, provider, protocol,
                        homepage_url, endpoint_url, source_url, capabilities, verification_status,
                        observed_at, created_at, updated_at
                    ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'DISCOVERED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
                    """,
                    id, slug, resource.name(), resource.description(), resource.resourceType(),
                    resource.provider(), resource.protocol(), resource.homepageUrl(), resource.endpointUrl(),
                    resource.sourceUrl(), capabilities
            );
        } else {
            jdbcTemplate.update("""
                    UPDATE agent_resource
                    SET slug = ?, name = ?, description = ?, resource_type = ?, provider = ?, protocol = ?,
                        homepage_url = ?, endpoint_url = ?, capabilities = ?, verification_status = 'DISCOVERED',
                        observed_at = CURRENT_TIMESTAMP, updated_at = CURRENT_TIMESTAMP
                    WHERE source_url = ?
                    """,
                    slug, resource.name(), resource.description(), resource.resourceType(), resource.provider(),
                    resource.protocol(), resource.homepageUrl(), resource.endpointUrl(), capabilities, resource.sourceUrl()
            );
        }

        return new ResourceIngestionResult(resourceSearchService.getById(id), created);
    }

    private String uniqueSlug(String requestedSlug, String id, String sourceUrl) {
        List<String> conflicts = jdbcTemplate.query(
                "SELECT id FROM agent_resource WHERE slug = ? AND source_url <> ?",
                (resultSet, rowNumber) -> resultSet.getString("id"),
                requestedSlug,
                sourceUrl
        );
        if (conflicts.isEmpty()) {
            return requestedSlug;
        }

        String suffix = id.replace("-", "").substring(0, 8);
        String base = requestedSlug.substring(0, Math.min(requestedSlug.length(), 111));
        return base + "-" + suffix;
    }
}
