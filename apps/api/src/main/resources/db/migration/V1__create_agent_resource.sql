CREATE TABLE agent_resource (
    id VARCHAR(36) PRIMARY KEY,
    slug VARCHAR(120) NOT NULL UNIQUE,
    name VARCHAR(200) NOT NULL,
    description TEXT NOT NULL,
    resource_type VARCHAR(40) NOT NULL,
    provider VARCHAR(200) NOT NULL,
    protocol VARCHAR(40) NOT NULL,
    homepage_url VARCHAR(2048),
    endpoint_url VARCHAR(2048),
    source_url VARCHAR(2048) NOT NULL,
    capabilities TEXT NOT NULL DEFAULT '',
    verification_status VARCHAR(40) NOT NULL DEFAULT 'DISCOVERED',
    observed_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_agent_resource_type ON agent_resource (resource_type);
CREATE INDEX idx_agent_resource_protocol ON agent_resource (protocol);
CREATE INDEX idx_agent_resource_provider ON agent_resource (provider);
CREATE INDEX idx_agent_resource_status ON agent_resource (verification_status);

-- Local demo records only; these are not real integrations or live endpoints.
INSERT INTO agent_resource (
    id, slug, name, description, resource_type, provider, protocol,
    homepage_url, endpoint_url, source_url, capabilities, verification_status
) VALUES
(
    '11111111-1111-4111-8111-111111111111',
    'demo-weather-mcp',
    'Demo Weather Tools',
    'Example MCP resource used to verify search and filtering during local development.',
    'MCP_SERVER',
    'AgentVerse Demo',
    'MCP',
    'https://example.org/demo-weather',
    NULL,
    'https://example.org/demo-weather',
    'weather lookup|forecast search',
    'DEMO'
),
(
    '22222222-2222-4222-8222-222222222222',
    'demo-research-agent',
    'Demo Research Agent',
    'Example agent card representing a research assistant; no live endpoint is configured.',
    'A2A_AGENT',
    'AgentVerse Demo',
    'A2A',
    'https://example.org/demo-research',
    NULL,
    'https://example.org/demo-research',
    'web research|summarization',
    'DEMO'
),
(
    '33333333-3333-4333-8333-333333333333',
    'demo-product-api',
    'Demo Product API',
    'Example API catalogue entry for local search UI development; not a real commerce integration.',
    'OPENAPI_API',
    'AgentVerse Demo',
    'OPENAPI',
    'https://example.org/demo-products',
    NULL,
    'https://example.org/demo-products/openapi.json',
    'product search|product details',
    'DEMO'
);
