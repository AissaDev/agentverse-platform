package io.agentverse.api.browser;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:agentverse_browser_authorization_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE")
@ActiveProfiles("test")
class BrowserAuthorizationServiceTest {
    private static final String ENDPOINT = "/api/v1/browser/sessions";
    private static final String GATEWAY_KEY = "test-browser-gateway-secret-with-at-least-32-bytes";
    private static final String RESOURCE_ID = "aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa";
    private static final String PRINCIPAL = "user:alice";

    @Autowired
    private BrowserAuthorizationService authorizationService;

    @Autowired
    private BrowserSessionService sessionService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void resetResourceVerification() {
        jdbcTemplate.update("UPDATE agent_resource SET verification_status = 'VERIFIED' WHERE id = ?", RESOURCE_ID);
    }

    @Test
    void grantsOnlyExactPrincipalSessionResourceAndScopeAfterConsent() {
        BrowserSessionResponse session = sessionService.create(PRINCIPAL,
                new BrowserSessionRequest(RESOURCE_ID, java.util.List.of("tools:read", "profile:basic"), 15));

        assertThat(authorizationService.isAuthorized(PRINCIPAL, session.id(), RESOURCE_ID, "tools:read")).isFalse();

        sessionService.consent(session.id(), PRINCIPAL);

        assertThat(authorizationService.isAuthorized(PRINCIPAL, session.id(), RESOURCE_ID, "tools:read")).isTrue();
        assertThat(authorizationService.isAuthorized("user:bob", session.id(), RESOURCE_ID, "tools:read")).isFalse();
        assertThat(authorizationService.isAuthorized(PRINCIPAL, session.id(), "bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb", "tools:read")).isFalse();
        assertThat(authorizationService.isAuthorized(PRINCIPAL, session.id(), RESOURCE_ID, "tools:write")).isFalse();
        assertThat(authorizationService.isAuthorized(PRINCIPAL, session.id(), RESOURCE_ID, "TOOLS:READ")).isFalse();
        assertThat(authorizationService.isAuthorized(null, session.id(), RESOURCE_ID, "tools:read")).isFalse();

        sessionService.revoke(session.id(), PRINCIPAL);
        assertThat(authorizationService.isAuthorized(PRINCIPAL, session.id(), RESOURCE_ID, "tools:read")).isFalse();
    }

    @Test
    void deniesExpiredGrantEvenWhenSessionStillClaimsConsent() {
        BrowserSessionResponse session = sessionService.create(PRINCIPAL,
                new BrowserSessionRequest(RESOURCE_ID, java.util.List.of("tools:read"), 15));
        sessionService.consent(session.id(), PRINCIPAL);
        jdbcTemplate.update("UPDATE agent_browser_permission_grant SET expires_at = CURRENT_TIMESTAMP - INTERVAL '1' SECOND WHERE session_id = ?",
                session.id());

        assertThat(authorizationService.isAuthorized(PRINCIPAL, session.id(), RESOURCE_ID, "tools:read")).isFalse();
    }

    @Test
    void deniesExpiredSessionEvenWhenGrantIsActive() {
        BrowserSessionResponse session = sessionService.create(PRINCIPAL,
                new BrowserSessionRequest(RESOURCE_ID, java.util.List.of("tools:read"), 15));
        sessionService.consent(session.id(), PRINCIPAL);
        jdbcTemplate.update("UPDATE agent_browser_session SET expires_at = CURRENT_TIMESTAMP - INTERVAL '1' SECOND WHERE id = ?",
                session.id());

        assertThat(authorizationService.isAuthorized(PRINCIPAL, session.id(), RESOURCE_ID, "tools:read")).isFalse();
    }
}
