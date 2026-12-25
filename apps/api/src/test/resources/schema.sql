CREATE TABLE agent_resource (
    id VARCHAR(36) PRIMARY KEY,
    slug VARCHAR(120) NOT NULL UNIQUE,
    name VARCHAR(200) NOT NULL,
    description VARCHAR(4000) NOT NULL,
    resource_type VARCHAR(40) NOT NULL,
    provider VARCHAR(200) NOT NULL,
    protocol VARCHAR(40) NOT NULL,
    homepage_url VARCHAR(2048),
    endpoint_url VARCHAR(2048),
    source_url VARCHAR(2048) NOT NULL,
    capabilities VARCHAR(2000) NOT NULL,
    verification_status VARCHAR(40) NOT NULL,
    observed_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);
CREATE UNIQUE INDEX uq_agent_resource_source_url ON agent_resource (source_url);
