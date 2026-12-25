-- Persist each approved scope independently so authorization can be evaluated deny-by-default.
CREATE TABLE agent_browser_permission_grant (
    id VARCHAR(36) PRIMARY KEY,
    session_id VARCHAR(36) NOT NULL REFERENCES agent_browser_session(id),
    principal_id VARCHAR(200) NOT NULL,
    resource_id VARCHAR(36) NOT NULL REFERENCES agent_resource(id),
    permission_scope VARCHAR(64) NOT NULL,
    state VARCHAR(16) NOT NULL CHECK (state IN ('ACTIVE', 'REVOKED', 'EXPIRED')),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    revoked_at TIMESTAMP WITH TIME ZONE,
    CONSTRAINT uq_browser_grant_session_scope UNIQUE (session_id, permission_scope),
    CONSTRAINT ck_browser_grant_revocation CHECK (
        (state = 'REVOKED' AND revoked_at IS NOT NULL)
        OR (state <> 'REVOKED' AND revoked_at IS NULL)
    )
);

CREATE INDEX idx_browser_grant_principal_scope
    ON agent_browser_permission_grant (principal_id, permission_scope, state, expires_at);
CREATE INDEX idx_browser_grant_resource
    ON agent_browser_permission_grant (resource_id, permission_scope, state);
