package io.agentverse.api.browser;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import static org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE;
import static org.springframework.http.HttpStatus.UNAUTHORIZED;

@RestController
@RequestMapping("/api/v1/browser/sessions")
public class BrowserSessionController {
    private static final String GATEWAY_KEY_HEADER = "X-AgentVerse-Gateway-Key";
    private static final String PRINCIPAL_HEADER = "X-AgentVerse-Principal";

    private final BrowserSessionService service;
    private final String gatewaySecret;

    public BrowserSessionController(
            BrowserSessionService service,
            @Value("${agentverse.browser.gateway-secret:}") String gatewaySecret
    ) {
        this.service = service;
        this.gatewaySecret = gatewaySecret == null ? "" : gatewaySecret;
    }

    @PostMapping
    public ResponseEntity<BrowserSessionResponse> create(
            @RequestHeader(name = GATEWAY_KEY_HEADER, required = false) String gatewayKey,
            @RequestHeader(name = PRINCIPAL_HEADER, required = false) String principal,
            @RequestBody BrowserSessionRequest request
    ) {
        authorize(gatewayKey);
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(principal, request));
    }

    @GetMapping("/{sessionId}")
    public BrowserSessionResponse get(
            @RequestHeader(name = GATEWAY_KEY_HEADER, required = false) String gatewayKey,
            @RequestHeader(name = PRINCIPAL_HEADER, required = false) String principal,
            @PathVariable String sessionId
    ) {
        authorize(gatewayKey);
        return service.find(sessionId, principal);
    }

    @PostMapping("/{sessionId}/consent")
    public BrowserSessionResponse consent(
            @RequestHeader(name = GATEWAY_KEY_HEADER, required = false) String gatewayKey,
            @RequestHeader(name = PRINCIPAL_HEADER, required = false) String principal,
            @PathVariable String sessionId
    ) {
        authorize(gatewayKey);
        return service.consent(sessionId, principal);
    }

    @PostMapping("/{sessionId}/revoke")
    public BrowserSessionResponse revoke(
            @RequestHeader(name = GATEWAY_KEY_HEADER, required = false) String gatewayKey,
            @RequestHeader(name = PRINCIPAL_HEADER, required = false) String principal,
            @PathVariable String sessionId
    ) {
        authorize(gatewayKey);
        return service.revoke(sessionId, principal);
    }

    private void authorize(String providedKey) {
        if (gatewaySecret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new org.springframework.web.server.ResponseStatusException(
                    SERVICE_UNAVAILABLE, "Browser governance requires a configured gateway secret of at least 32 bytes");
        }
        if (providedKey == null || !MessageDigest.isEqual(
                gatewaySecret.getBytes(StandardCharsets.UTF_8),
                providedKey.getBytes(StandardCharsets.UTF_8))) {
            throw new org.springframework.web.server.ResponseStatusException(UNAUTHORIZED, "Invalid gateway credentials");
        }
    }
}
