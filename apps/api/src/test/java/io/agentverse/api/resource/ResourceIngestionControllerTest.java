package io.agentverse.api.resource;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:agentverse_ingestion_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ResourceIngestionControllerTest {
    private static final String ENDPOINT = "/api/v1/ingestion/resources";
    private static final String API_KEY = "test-ingestion-secret-with-at-least-32-bytes";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void rejectsRequestsWithoutTheIngestionKey() throws Exception {
        mockMvc.perform(post(ENDPOINT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(resourceJson("44444444-4444-4444-8444-444444444444",
                                "protected-ingestion-agent", "https://catalog.example.org/agents/protected.json",
                                "https://agent.example.org/a2a", "Protected Agent")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void createsAndThenUpdatesAResourceByItsSourceUrl() throws Exception {
        String sourceUrl = "https://catalog.example.org/agents/idempotent.json";

        mockMvc.perform(post(ENDPOINT)
                        .header("X-AgentVerse-Ingestion-Key", API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(resourceJson("55555555-5555-4555-8555-555555555555",
                                "idempotent-agent", sourceUrl, "https://agent.example.org/a2a", "First Agent")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.created", is(true)))
                .andExpect(jsonPath("$.resource.verificationStatus", is("DISCOVERED")));

        mockMvc.perform(post(ENDPOINT)
                        .header("X-AgentVerse-Ingestion-Key", API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(resourceJson("66666666-6666-4666-8666-666666666666",
                                "idempotent-agent-v2", sourceUrl, "https://agent.example.org/v2/a2a", "Updated Agent")
                                .replace("\"verificationStatus\":\"UNVERIFIED\"",
                                        "\"verificationStatus\":\"VERIFIED\"")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.created", is(false)))
                .andExpect(jsonPath("$.resource.id", is("55555555-5555-4555-8555-555555555555")))
                .andExpect(jsonPath("$.resource.name", is("Updated Agent")))
                .andExpect(jsonPath("$.resource.verificationStatus", is("DISCOVERED")));
    }

    @Test
    void rejectsPrivateEndpointUrls() throws Exception {
        mockMvc.perform(post(ENDPOINT)
                        .header("X-AgentVerse-Ingestion-Key", API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(resourceJson("77777777-7777-4777-8777-777777777777",
                                "private-endpoint-agent", "https://catalog.example.org/agents/private.json",
                                "http://127.0.0.1:8080/internal", "Private Endpoint Agent")))
                .andExpect(status().isBadRequest());
    }

    private String resourceJson(String id, String slug, String sourceUrl, String endpointUrl, String name) {
        return """
                {
                  "id": "%s",
                  "slug": "%s",
                  "name": "%s",
                  "description": "A discovered test resource.",
                  "resourceType": "A2A_AGENT",
                  "provider": "Example Publisher",
                  "protocol": "A2A",
                  "homepageUrl": "https://agent.example.org/",
                  "endpointUrl": "%s",
                  "sourceUrl": "%s",
                  "capabilities": ["documentation search", "summarization"],
                  "verificationStatus": "UNVERIFIED"
                }
                """.formatted(id, slug, name, endpointUrl, sourceUrl);
    }
}
