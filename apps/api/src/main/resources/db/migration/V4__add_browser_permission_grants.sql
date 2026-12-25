ALTER TABLE agent_browser_session
    DROP CONSTRAINT agent_browser_session_state_check;
ALTER TABLE agent_browser_session
    ADD CONSTRAINT agent_browser_session_state_check
    CHECK (state IN ('CREATED', 'CONSENTED', 'DENIED', 'REVOKED', 'EXPIRED'));

ALTER TABLE agent_browser_audit_event
    DROP CONSTRAINT agent_browser_audit_event_event_type_check;
ALTER TABLE agent_browser_audit_event
    ADD CONSTRAINT agent_browser_audit_event_event_type_check
    CHECK (event_type IN (
        'SESSION_CREATED', 'CONSENT_GRANTED', 'CONSENT_DENIED',
        'SESSION_REVOKED', 'SESSION_EXPIRED', 'GRANT_CREATED',
        'GRANT_REVOKED', 'POLICY_ALLOWED', 'POLICY_DENIED'
    ));

CREATE TABLE agent_browser_consent_decision (
    id VARCHAR(36) PRIMARY KEY,
    session_id VARCHAR(36) NOT NULL UNIQUE REFERENCES agent_browser_session(id),
    principal_id VARCHAR(200) NOT NULL,
    resource_id VARCHAR(36) NOT NULL REFERENCES agent_resource(id),
    action_summary VARCHAR(1000) NOT NULL,
    data_categories TEXT NOT NULL,
    policy_version VARCHAR(80) NOT NULL,
    decision VARCHAR(16) NOT NULL CHECK (decision IN ('GRANTED', 'DENIED')),
    decided_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_agent_browser_consent_principal ON agent_browser_consent_decision (principal_id, decided_at);

CREATE TABLE agent_browser_permission_grant (
    id VARCHAR(36) PRIMARY KEY,
    consent_decision_id VARCHAR(36) NOT NULL REFERENCES agent_browser_consent_decision(id),
    session_id VARCHAR(36) NOT NULL REFERENCES agent_browser_session(id),
    principal_id VARCHAR(200) NOT NULL,
    resource_id VARCHAR(36) NOT NULL REFERENCES agent_resource(id),
    permission_scope VARCHAR(64) NOT NULL,
    state VARCHAR(16) NOT NULL CHECK (state IN ('ACTIVE', 'REVOKED', 'EXPIRED')),
    granted_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    revoked_at TIMESTAMP WITH TIME ZONE,
    UNIQUE (consent_decision_id, permission_scope)
);

CREATE INDEX idx_agent_browser_grant_lookup
    ON agent_browser_permission_grant (session_id, resource_id, permission_scope, state, expires_at);
CREATE INDEX idx_agent_browser_grant_principal
    ON agent_browser_permission_grant (principal_id, state, expires_at);
