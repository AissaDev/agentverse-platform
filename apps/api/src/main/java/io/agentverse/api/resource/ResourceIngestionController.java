package io.agentverse.api.resource;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import static org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE;
import static org.springframework.http.HttpStatus.UNAUTHORIZED;

@RestController
@RequestMapping("/api/v1/ingestion/resources")
public class ResourceIngestionController {
    private static final String API_KEY_HEADER = "X-AgentVerse-Ingestion-Key";

    private final ResourceIngestionService ingestionService;
    private final String expectedApiKey;

    public ResourceIngestionController(
            ResourceIngestionService ingestionService,
            @Value("${agentverse.ingestion.api-key:}") String expectedApiKey
    ) {
        this.ingestionService = ingestionService;
        this.expectedApiKey = expectedApiKey == null ? "" : expectedApiKey;
    }

    @PostMapping
    public ResponseEntity<ResourceIngestionResult> ingest(
            @RequestHeader(name = API_KEY_HEADER, required = false) String providedApiKey,
            @RequestBody ResourceRecord resource
    ) {
        authorize(providedApiKey);
        ResourceIngestionResult result = ingestionService.ingest(resource);
        return ResponseEntity.status(result.created() ? HttpStatus.CREATED : HttpStatus.OK).body(result);
    }

    private void authorize(String providedApiKey) {
        if (expectedApiKey.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new ResponseStatusException(SERVICE_UNAVAILABLE, "Resource ingestion requires a configured secret of at least 32 bytes");
        }
        if (providedApiKey == null || !MessageDigest.isEqual(
                expectedApiKey.getBytes(StandardCharsets.UTF_8),
                providedApiKey.getBytes(StandardCharsets.UTF_8)
        )) {
            throw new ResponseStatusException(UNAUTHORIZED, "Invalid ingestion credentials");
        }
    }
}
