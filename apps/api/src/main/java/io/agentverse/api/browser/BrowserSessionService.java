package io.agentverse.api.browser;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
public class BrowserSessionService {
    private static final Pattern PERMISSION = Pattern.compile("[a-z][a-z0-9:_-]{0,63}");
    private static final int DEFAULT_TTL_MINUTES = 15;
    private static final int MAX_TTL_MINUTES = 60;

    private final JdbcTemplate jdbcTemplate;

    public BrowserSessionService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional
    public BrowserSessionResponse create(String principalId, BrowserSessionRequest request) {
        String principal = requirePrincipal(principalId);
        if (request == null || request.resourceId() == null || request.resourceId().isBlank()) {
            throw new IllegalArgumentException("resourceId is required");
        }
        List<String> permissions = validatePermissions(request.permissions());
        int ttl = request.ttlMinutes() == null ? DEFAULT_TTL_MINUTES : request.ttlMinutes();
        if (ttl < 5 || ttl > MAX_TTL_MINUTES) {
            throw new IllegalArgumentException("ttlMinutes must be between 5 and 60");
        }

        List<String> resourceStatuses = jdbcTemplate.query(
                "SELECT verification_status FROM agent_resource WHERE id = ?",
                (rs, row) -> rs.getString("verification_status"),
                request.resourceId()
        );
        if (resourceStatuses.isEmpty()) {
            throw new IllegalArgumentException("resource does not exist");
        }
        if (!"VERIFIED".equals(resourceStatuses.getFirst())) {
            throw new IllegalArgumentException("resource must be independently verified before a browser session can be created");
        }

        String id = UUID.randomUUID().toString();
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        OffsetDateTime expiresAt = now.plusMinutes(ttl);
        jdbcTemplate.update("""
                INSERT INTO agent_browser_session
                    (id, principal_id, resource_id, state, requested_permissions, expires_at, created_at, updated_at)
                VALUES (?, ?, ?, 'CREATED', ?, ?, ?, ?)
                """,
                id, principal, request.resourceId(), String.join("|", permissions),
                Timestamp.from(expiresAt.toInstant()), Timestamp.from(now.toInstant()), Timestamp.from(now.toInstant())
        );
        appendAudit(id, principal, "SESSION_CREATED", "permissions=" + String.join("|", permissions));
        return find(id, principal);
    }

    @Transactional
    public BrowserSessionResponse consent(String sessionId, String principalId) {
        String principal = requirePrincipal(principalId);
        BrowserSessionResponse current = find(sessionId, principal);
        if (!"CREATED".equals(current.state())) {
            throw new IllegalArgumentException("only a newly created session can receive consent");
        }
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        if (!current.expiresAt().isAfter(now)) {
            int expired = jdbcTemplate.update("""
                    UPDATE agent_browser_session SET state = 'EXPIRED', updated_at = ?
                    WHERE id = ? AND principal_id = ? AND state = 'CREATED'
                    """, Timestamp.from(now.toInstant()), sessionId, principal);
            if (expired == 1) {
                expireGrants(sessionId, now);
                appendAudit(sessionId, principal, "SESSION_EXPIRED", "session expired before consent");
            }
            return find(sessionId, principal);
        }

        int updated = jdbcTemplate.update("""
                UPDATE agent_browser_session
                SET state = 'CONSENTED', consented_at = ?, updated_at = ?
                WHERE id = ? AND principal_id = ? AND state = 'CREATED' AND expires_at > ?
                """,
                Timestamp.from(now.toInstant()), Timestamp.from(now.toInstant()),
                sessionId, principal, Timestamp.from(now.toInstant())
        );
        if (updated != 1) {
            throw new IllegalArgumentException("session state changed or session has expired; reload before retrying");
        }
        activateGrants(sessionId, principal, current, now);
        appendAudit(sessionId, principal, "CONSENT_GRANTED", "explicit user consent recorded; active scoped grants=" + current.permissions().size());
        return find(sessionId, principal);
    }

    @Transactional
    public BrowserSessionResponse revoke(String sessionId, String principalId) {
        String principal = requirePrincipal(principalId);
        BrowserSessionResponse current = find(sessionId, principal);
        if ("REVOKED".equals(current.state())) {
            return current;
        }
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        int updated = jdbcTemplate.update("""
                UPDATE agent_browser_session SET state = 'REVOKED', updated_at = ?
                WHERE id = ? AND principal_id = ? AND state <> 'REVOKED'
                """,
                Timestamp.from(now.toInstant()), sessionId, principal
        );
        if (updated == 1) {
            jdbcTemplate.update("""
                    UPDATE agent_browser_permission_grant
                    SET state = 'REVOKED', revoked_at = ?
                    WHERE session_id = ? AND principal_id = ? AND state = 'ACTIVE'
                    """, Timestamp.from(now.toInstant()), sessionId, principal);
            appendAudit(sessionId, principal, "SESSION_REVOKED", "session access and all active scoped grants revoked");
        }
        return find(sessionId, principal);
    }

    @Transactional(readOnly = true)
    public BrowserSessionResponse find(String sessionId, String principalId) {
        String principal = requirePrincipal(principalId);
        return jdbcTemplate.query("""
                SELECT id, resource_id, state, requested_permissions, created_at, expires_at, consented_at
                FROM agent_browser_session WHERE id = ? AND principal_id = ?
                """,
                (rs, row) -> new BrowserSessionResponse(
                        rs.getString("id"),
                        rs.getString("resource_id"),
                        rs.getString("state"),
                        List.of(rs.getString("requested_permissions").split("\\|")),
                        toOffsetDateTime(rs.getTimestamp("created_at")),
                        toOffsetDateTime(rs.getTimestamp("expires_at")),
                        toOffsetDateTime(rs.getTimestamp("consented_at"))
                ),
                sessionId, principal
        ).stream().findFirst().orElseThrow(() -> new IllegalArgumentException("session not found"));
    }

    private void activateGrants(String sessionId, String principal, BrowserSessionResponse session, OffsetDateTime now) {
        for (String scope : session.permissions()) {
            jdbcTemplate.update("""
                    INSERT INTO agent_browser_permission_grant
                        (id, session_id, principal_id, resource_id, permission_scope, state, created_at, expires_at)
                    VALUES (?, ?, ?, ?, ?, 'ACTIVE', ?, ?)
                    """,
                    UUID.randomUUID().toString(), sessionId, principal, session.resourceId(), scope,
                    Timestamp.from(now.toInstant()), Timestamp.from(session.expiresAt().toInstant()));
        }
    }

    private void expireGrants(String sessionId, OffsetDateTime now) {
        jdbcTemplate.update("""
                UPDATE agent_browser_permission_grant
                SET state = 'EXPIRED'
                WHERE session_id = ? AND state = 'ACTIVE' AND expires_at <= ?
                """, sessionId, Timestamp.from(now.toInstant()));
    }

    private void appendAudit(String sessionId, String actorId, String eventType, String details) {
        jdbcTemplate.update("""
                INSERT INTO agent_browser_audit_event (id, session_id, actor_id, event_type, details)
                VALUES (?, ?, ?, ?, ?)
                """, UUID.randomUUID().toString(), sessionId, actorId, eventType, details);
    }

    private List<String> validatePermissions(List<String> requested) {
        if (requested == null || requested.isEmpty() || requested.size() > 20
                || requested.stream().anyMatch(value -> value == null || !PERMISSION.matcher(value).matches())) {
            throw new IllegalArgumentException("between 1 and 20 valid lowercase permission scopes are required");
        }
        List<String> normalized = requested.stream().distinct().sorted().toList();
        if (normalized.size() != requested.size()) {
            throw new IllegalArgumentException("permissions must be unique lowercase scope identifiers");
        }
        return normalized;
    }

    private String requirePrincipal(String principalId) {
        if (principalId == null || principalId.isBlank() || principalId.length() > 200) {
            throw new IllegalArgumentException("a trusted principal identity is required");
        }
        return principalId;
    }

    private OffsetDateTime toOffsetDateTime(Timestamp value) {
        return value == null ? null : value.toInstant().atOffset(ZoneOffset.UTC);
    }
}
