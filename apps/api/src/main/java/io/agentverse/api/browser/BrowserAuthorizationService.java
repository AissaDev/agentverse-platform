package io.agentverse.api.browser;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.regex.Pattern;

/**
 * Evaluates a browser permission at the point of use.
 *
 * <p>Authorization is deliberately fail-closed: a grant is usable only when the
 * principal, session, resource and scope all match and both the session and
 * grant remain consented/active and unexpired.</p>
 *
 * <p>The caller must supply a principal established by an authenticated,
 * trusted gateway. This service does not authenticate HTTP headers.</p>
 */
@Service
public class BrowserAuthorizationService {
    private static final Pattern SCOPE = Pattern.compile("[a-z][a-z0-9:_-]{0,63}");

    private final JdbcTemplate jdbcTemplate;

    public BrowserAuthorizationService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional(readOnly = true)
    public boolean isAuthorized(String principalId, String sessionId, String resourceId, String permissionScope) {
        if (isBlankOrTooLong(principalId, 200)
                || isBlankOrTooLong(sessionId, 36)
                || isBlankOrTooLong(resourceId, 36)
                || permissionScope == null
                || !SCOPE.matcher(permissionScope).matches()) {
            return false;
        }

        Integer matchingGrants = jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM agent_browser_permission_grant grant_record
                JOIN agent_browser_session browser_session
                  ON browser_session.id = grant_record.session_id
                WHERE grant_record.session_id = ?
                  AND grant_record.principal_id = ?
                  AND grant_record.resource_id = ?
                  AND grant_record.permission_scope = ?
                  AND grant_record.state = 'ACTIVE'
                  AND grant_record.expires_at > CURRENT_TIMESTAMP
                  AND browser_session.principal_id = ?
                  AND browser_session.resource_id = ?
                  AND browser_session.state = 'CONSENTED'
                  AND browser_session.expires_at > CURRENT_TIMESTAMP
                """, Integer.class,
                sessionId, principalId, resourceId, permissionScope,
                principalId, resourceId);
        return matchingGrants != null && matchingGrants == 1;
    }

    private boolean isBlankOrTooLong(String value, int maxLength) {
        return value == null || value.isBlank() || value.length() > maxLength;
    }
}
