CREATE TABLE agent_browser_session (
    id VARCHAR(36) PRIMARY KEY,
    principal_id VARCHAR(200) NOT NULL,
    resource_id VARCHAR(36) NOT NULL REFERENCES agent_resource(id),
    state VARCHAR(32) NOT NULL,
    requested_permissions TEXT NOT NULL,
    consented_at TIMESTAMP WITH TIME ZONE,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE agent_browser_audit_event (
    id VARCHAR(36) PRIMARY KEY,
    session_id VARCHAR(36) NOT NULL REFERENCES agent_browser_session(id),
    actor_id VARCHAR(200) NOT NULL,
    event_type VARCHAR(40) NOT NULL,
    details TEXT NOT NULL DEFAULT '',
    occurred_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE agent_browser_consent_decision (
    id VARCHAR(36) PRIMARY KEY,
    session_id VARCHAR(36) NOT NULL UNIQUE REFERENCES agent_browser_session(id),
    principal_id VARCHAR(200) NOT NULL,
    resource_id VARCHAR(36) NOT NULL REFERENCES agent_resource(id),
    action_summary VARCHAR(1000) NOT NULL,
    data_categories TEXT NOT NULL,
    policy_version VARCHAR(80) NOT NULL,
    decision VARCHAR(16) NOT NULL,
    decided_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE agent_browser_permission_grant (
    id VARCHAR(36) PRIMARY KEY,
    consent_decision_id VARCHAR(36) NOT NULL REFERENCES agent_browser_consent_decision(id),
    session_id VARCHAR(36) NOT NULL REFERENCES agent_browser_session(id),
    principal_id VARCHAR(200) NOT NULL,
    resource_id VARCHAR(36) NOT NULL REFERENCES agent_resource(id),
    permission_scope VARCHAR(64) NOT NULL,
    state VARCHAR(16) NOT NULL,
    granted_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    revoked_at TIMESTAMP WITH TIME ZONE,
    UNIQUE (consent_decision_id, permission_scope)
);
