package io.agentverse.api.resource;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import static org.springframework.http.HttpStatus.NOT_FOUND;

@Service
public class ResourceSearchService {
    private static final int MAX_PAGE_SIZE = 100;

    private final JdbcTemplate jdbcTemplate;

    private final RowMapper<ResourceRecord> rowMapper = (resultSet, rowNumber) -> {
        String rawCapabilities = resultSet.getString("capabilities");
        List<String> capabilities = rawCapabilities == null || rawCapabilities.isBlank()
                ? List.of()
                : Arrays.stream(rawCapabilities.split("\\|"))
                        .map(String::trim)
                        .filter(value -> !value.isBlank())
                        .toList();

        return new ResourceRecord(
                resultSet.getString("id"),
                resultSet.getString("slug"),
                resultSet.getString("name"),
                resultSet.getString("description"),
                resultSet.getString("resource_type"),
                resultSet.getString("provider"),
                resultSet.getString("protocol"),
                resultSet.getString("homepage_url"),
                resultSet.getString("endpoint_url"),
                resultSet.getString("source_url"),
                capabilities,
                resultSet.getString("verification_status")
        );
    };

    public ResourceSearchService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public ResourcePage search(String query, String type, String protocol, int page, int size) {
        if (page < 0) {
            throw new IllegalArgumentException("page must be greater than or equal to zero");
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException("size must be between 1 and " + MAX_PAGE_SIZE);
        }

        StringBuilder where = new StringBuilder(" WHERE 1 = 1");
        List<Object> parameters = new ArrayList<>();

        if (query != null && !query.isBlank()) {
            String pattern = "%" + query.trim().toLowerCase(Locale.ROOT) + "%";
            where.append(" AND (LOWER(name) LIKE ? OR LOWER(description) LIKE ? ")
                    .append("OR LOWER(provider) LIKE ? OR LOWER(capabilities) LIKE ?)");
            parameters.add(pattern);
            parameters.add(pattern);
            parameters.add(pattern);
            parameters.add(pattern);
        }

        if (type != null && !type.isBlank()) {
            where.append(" AND UPPER(resource_type) = ?");
            parameters.add(type.trim().toUpperCase(Locale.ROOT));
        }

        if (protocol != null && !protocol.isBlank()) {
            where.append(" AND UPPER(protocol) = ?");
            parameters.add(protocol.trim().toUpperCase(Locale.ROOT));
        }

        Long total = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM agent_resource" + where,
                Long.class,
                parameters.toArray()
        );
        long totalElements = total == null ? 0L : total;

        List<Object> pageParameters = new ArrayList<>(parameters);
        pageParameters.add(size);
        pageParameters.add((long) page * size);

        List<ResourceRecord> records = jdbcTemplate.query(
                "SELECT id, slug, name, description, resource_type, provider, protocol, "
                        + "homepage_url, endpoint_url, source_url, capabilities, verification_status "
                        + "FROM agent_resource" + where
                        + " ORDER BY name ASC LIMIT ? OFFSET ?",
                rowMapper,
                pageParameters.toArray()
        );

        int totalPages = totalElements == 0 ? 0 : (int) Math.ceil((double) totalElements / size);
        return new ResourcePage(records, page, size, totalElements, totalPages);
    }

    public ResourceRecord getById(String id) {
        List<ResourceRecord> records = jdbcTemplate.query(
                "SELECT id, slug, name, description, resource_type, provider, protocol, "
                        + "homepage_url, endpoint_url, source_url, capabilities, verification_status "
                        + "FROM agent_resource WHERE id = ?",
                rowMapper,
                id
        );
        if (records.isEmpty()) {
            throw new ResponseStatusException(NOT_FOUND, "Resource not found");
        }
        return records.getFirst();
    }
}
