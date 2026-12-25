package io.agentverse.api.browser;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:agentverse_browser_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class BrowserSessionControllerTest {
    private static final String ENDPOINT = "/api/v1/browser/sessions";
    private static final String GATEWAY_KEY = "test-browser-gateway-secret-with-at-least-32-bytes";
    private static final String RESOURCE_ID = "aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa";
    private static final String PRINCIPAL = "user:alice";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void resetResourceVerification() {
        jdbcTemplate.update("UPDATE agent_resource SET verification_status = 'DISCOVERED' WHERE id = ?", RESOURCE_ID);
    }

    @Test
    void rejectsRequestsWithoutTrustedGatewayCredentials() throws Exception {
        mockMvc.perform(post(ENDPOINT)
                        .header("X-AgentVerse-Principal", PRINCIPAL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void refusesToCreateSessionsForUnverifiedResources() throws Exception {
        mockMvc.perform(post(ENDPOINT)
                        .header("X-AgentVerse-Gateway-Key", GATEWAY_KEY)
                        .header("X-AgentVerse-Principal", PRINCIPAL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("independently verified")));
    }

    @Test
    void rejectsNullAndDuplicatePermissionScopes() throws Exception {
        jdbcTemplate.update("UPDATE agent_resource SET verification_status = 'VERIFIED' WHERE id = ?", RESOURCE_ID);
        mockMvc.perform(post(ENDPOINT)
                        .header("X-AgentVerse-Gateway-Key", GATEWAY_KEY)
                        .header("X-AgentVerse-Principal", PRINCIPAL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"resourceId":"%s","permissions":["tools:read",null],"ttlMinutes":15}
                                """.formatted(RESOURCE_ID)))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post(ENDPOINT)
                        .header("X-AgentVerse-Gateway-Key", GATEWAY_KEY)
                        .header("X-AgentVerse-Principal", PRINCIPAL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"resourceId":"%s","permissions":["tools:read","tools:read"],"ttlMinutes":15}
                                """.formatted(RESOURCE_ID)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void recordsExplicitConsentAndAllowsThePrincipalToRevokeTheSession() throws Exception {
        jdbcTemplate.update("UPDATE agent_resource SET verification_status = 'VERIFIED' WHERE id = ?", RESOURCE_ID);
        String response = mockMvc.perform(post(ENDPOINT)
                        .header("X-AgentVerse-Gateway-Key", GATEWAY_KEY)
                        .header("X-AgentVerse-Principal", PRINCIPAL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.state", is("CREATED")))
                .andReturn().getResponse().getContentAsString();

        String sessionId = response.split("\"id\":\"")[1].split("\"")[0];
        mockMvc.perform(get(ENDPOINT + "/" + sessionId)
                        .header("X-AgentVerse-Gateway-Key", GATEWAY_KEY)
                        .header("X-AgentVerse-Principal", "user:bob"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post(ENDPOINT + "/" + sessionId + "/consent")
                        .header("X-AgentVerse-Gateway-Key", GATEWAY_KEY)
                        .header("X-AgentVerse-Principal", PRINCIPAL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state", is("CONSENTED")))
                .andExpect(jsonPath("$.consentedAt").isNotEmpty());

        Integer activeGrants = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM agent_browser_permission_grant WHERE session_id = ? AND state = 'ACTIVE'",
                Integer.class, sessionId);
        org.assertj.core.api.Assertions.assertThat(activeGrants).isEqualTo(2);
        Integer grantsForAnotherPrincipal = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM agent_browser_permission_grant WHERE session_id = ? AND principal_id = ?",
                Integer.class, sessionId, "user:bob");
        org.assertj.core.api.Assertions.assertThat(grantsForAnotherPrincipal).isZero();

        mockMvc.perform(post(ENDPOINT + "/" + sessionId + "/revoke")
                        .header("X-AgentVerse-Gateway-Key", GATEWAY_KEY)
                        .header("X-AgentVerse-Principal", PRINCIPAL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state", is("REVOKED")));

        Integer revokedGrants = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM agent_browser_permission_grant WHERE session_id = ? AND state = 'REVOKED' AND revoked_at IS NOT NULL",
                Integer.class, sessionId);
        org.assertj.core.api.Assertions.assertThat(revokedGrants).isEqualTo(2);

        Integer auditEvents = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM agent_browser_audit_event WHERE session_id = ?", Integer.class, sessionId);
        org.assertj.core.api.Assertions.assertThat(auditEvents).isEqualTo(3);
    }

    @Test
    void persistsExpiryAndAuditEventWhenConsentArrivesAfterDeadline() throws Exception {
        jdbcTemplate.update("UPDATE agent_resource SET verification_status = 'VERIFIED' WHERE id = ?", RESOURCE_ID);
        String response = mockMvc.perform(post(ENDPOINT)
                        .header("X-AgentVerse-Gateway-Key", GATEWAY_KEY)
                        .header("X-AgentVerse-Principal", PRINCIPAL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson()))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String sessionId = response.split("\"id\":\"")[1].split("\"")[0];
        jdbcTemplate.update("UPDATE agent_browser_session SET expires_at = CURRENT_TIMESTAMP - INTERVAL '1' MINUTE WHERE id = ?", sessionId);

        mockMvc.perform(post(ENDPOINT + "/" + sessionId + "/consent")
                        .header("X-AgentVerse-Gateway-Key", GATEWAY_KEY)
                        .header("X-AgentVerse-Principal", PRINCIPAL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state", is("EXPIRED")));

        Integer auditEvents = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM agent_browser_audit_event WHERE session_id = ? AND event_type = 'SESSION_EXPIRED'",
                Integer.class, sessionId);
        org.assertj.core.api.Assertions.assertThat(auditEvents).isEqualTo(1);
    }


    private String sessionIdFrom(String json) {
        Matcher matcher = Pattern.compile("\"id\"\\s*:\\s*\"([^\"]+)\"").matcher(json);
        if (!matcher.find()) {
            throw new AssertionError("session id missing from response");
        }
        return matcher.group(1);
    }

    private String requestJson() {
        return """
                {
                  "resourceId": "%s",
                  "permissions": ["tools:read", "profile:basic"],
                  "ttlMinutes": 15
                }
                """.formatted(RESOURCE_ID);
    }
}
