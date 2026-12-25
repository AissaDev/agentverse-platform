CREATE TABLE agent_browser_session (
    id VARCHAR(36) PRIMARY KEY,
    principal_id VARCHAR(200) NOT NULL,
    resource_id VARCHAR(36) NOT NULL REFERENCES agent_resource(id),
    state VARCHAR(32) NOT NULL CHECK (state IN ('CREATED', 'CONSENTED', 'REVOKED', 'EXPIRED')),
    requested_permissions TEXT NOT NULL,
    consented_at TIMESTAMP WITH TIME ZONE,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_agent_browser_session_principal ON agent_browser_session (principal_id, created_at);
CREATE INDEX idx_agent_browser_session_resource ON agent_browser_session (resource_id, created_at);
CREATE INDEX idx_agent_browser_session_expiry ON agent_browser_session (expires_at, state);

CREATE TABLE agent_browser_audit_event (
    id VARCHAR(36) PRIMARY KEY,
    session_id VARCHAR(36) NOT NULL REFERENCES agent_browser_session(id),
    actor_id VARCHAR(200) NOT NULL,
    event_type VARCHAR(40) NOT NULL CHECK (event_type IN ('SESSION_CREATED', 'CONSENT_GRANTED', 'SESSION_REVOKED', 'SESSION_EXPIRED')),
    details TEXT NOT NULL DEFAULT '',
    occurred_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_agent_browser_audit_session ON agent_browser_audit_event (session_id, occurred_at);

-- Audit history is append-only. Application credentials should never receive UPDATE/DELETE grants
-- on this table; this trigger adds a database-level guard for accidental mutations.
CREATE FUNCTION prevent_agent_browser_audit_mutation() RETURNS trigger AS $$
BEGIN
    RAISE EXCEPTION 'agent_browser_audit_event is append-only';
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_agent_browser_audit_immutable
BEFORE UPDATE OR DELETE ON agent_browser_audit_event
FOR EACH ROW EXECUTE FUNCTION prevent_agent_browser_audit_mutation();
