INSERT INTO agent_resource (
    id, slug, name, description, resource_type, provider, protocol,
    homepage_url, endpoint_url, source_url, capabilities, verification_status
) VALUES (
    'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
    'test-agent',
    'Test Research Agent',
    'Searches documentation and summarizes results.',
    'A2A_AGENT',
    'Test Provider',
    'A2A',
    'https://example.org/test-agent',
    NULL,
    'https://example.org/test-agent/agent-card.json',
    'documentation search|summarization',
    'DISCOVERED'
);
