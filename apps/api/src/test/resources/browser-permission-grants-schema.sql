CREATE TABLE agent_browser_permission_grant (
    id VARCHAR(36) PRIMARY KEY,
    session_id VARCHAR(36) NOT NULL REFERENCES agent_browser_session(id),
    principal_id VARCHAR(200) NOT NULL,
    resource_id VARCHAR(36) NOT NULL REFERENCES agent_resource(id),
    permission_scope VARCHAR(64) NOT NULL,
    state VARCHAR(16) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    revoked_at TIMESTAMP WITH TIME ZONE,
    CONSTRAINT uq_browser_grant_session_scope UNIQUE (session_id, permission_scope)
);
