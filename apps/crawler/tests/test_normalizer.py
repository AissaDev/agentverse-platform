import pytest

from agentverse_crawler.normalizer import DescriptorError, normalize_descriptor, validate_http_url


def test_normalizes_a2a_agent_card():
    resource = normalize_descriptor(
        {
            "name": "Research Agent",
            "description": "Searches public documentation.",
            "url": "https://agent.example.org/a2a",
            "skills": [
                {"id": "search", "name": "Documentation Search"},
                {"id": "summary", "name": "Summarization"},
            ],
        },
        "https://agent.example.org/.well-known/agent-card.json",
    )

    assert resource["resourceType"] == "A2A_AGENT"
    assert resource["protocol"] == "A2A"
    assert resource["endpointUrl"] == "https://agent.example.org/a2a"
    assert resource["capabilities"] == ["Documentation Search", "Summarization"]
    assert resource["verificationStatus"] == "DISCOVERED"


def test_normalizes_mcp_metadata():
    resource = normalize_descriptor(
        {
            "name": "example/mcp-weather",
            "description": "Weather lookup tools.",
            "tools": [
                {"name": "get_weather", "description": "Get current weather"},
                {"name": "get_forecast", "description": "Get forecast"},
            ],
        },
        "https://catalog.example.org/servers/weather.json",
    )

    assert resource["resourceType"] == "MCP_SERVER"
    assert resource["capabilities"] == ["get_weather", "get_forecast"]


def test_normalizes_openapi_operations():
    resource = normalize_descriptor(
        {
            "openapi": "3.1.0",
            "info": {"title": "Catalog API", "description": "Search a product catalog."},
            "servers": [{"url": "https://api.example.org"}],
            "paths": {
                "/products": {"get": {"operationId": "searchProducts"}},
                "/products/{id}": {"get": {"operationId": "getProduct"}},
            },
        },
        "https://api.example.org/openapi.json",
    )

    assert resource["resourceType"] == "OPENAPI_API"
    assert resource["endpointUrl"] == "https://api.example.org"
    assert resource["capabilities"] == ["searchProducts", "getProduct"]


@pytest.mark.parametrize(
    "url",
    [
        "file:///etc/passwd",
        "http://localhost:8080/admin",
        "http://127.0.0.1:8080/",
        "http://10.0.0.12/",
        "https://user:pass@example.org/",
        "http://service.local/",
    ],
)
def test_rejects_obviously_unsafe_urls(url):
    with pytest.raises(DescriptorError):
        validate_http_url(url)


def test_rejects_unknown_descriptor_shape():
    with pytest.raises(DescriptorError, match="unsupported descriptor"):
        normalize_descriptor({"title": "not enough metadata"}, "https://example.org/descriptor.json")
