import json

import pytest

from agentverse_crawler import cli


class FakeResponse:
    def __init__(self, body: bytes):
        self.body = body

    def __enter__(self):
        return self

    def __exit__(self, exception_type, exception, traceback):
        return False

    def read(self, limit: int) -> bytes:
        return self.body[:limit]


class FakeOpener:
    def __init__(self, response: FakeResponse):
        self.response = response
        self.request = None
        self.timeout = None

    def open(self, request, timeout: int):
        self.request = request
        self.timeout = timeout
        return self.response


def test_accepts_local_http_api_url_for_development():
    assert cli.validate_registry_api_url(
        "http://localhost:8080/api/v1/ingestion/resources"
    ).startswith("http://localhost")


@pytest.mark.parametrize(
    "url",
    [
        "http://registry.example.org/api/v1/ingestion/resources",
        "file:///tmp/ingestion",
        "https://user:secret@registry.example.org/ingestion",
        "https://registry.example.org:99999/ingestion",
    ],
)
def test_rejects_unsafe_registry_api_urls(url):
    with pytest.raises(ValueError):
        cli.validate_registry_api_url(url)


def test_submits_json_with_api_key_and_does_not_follow_redirects(monkeypatch):
    response_body = json.dumps({"created": True}).encode("utf-8")
    opener = FakeOpener(FakeResponse(response_body))
    handlers = []

    def fake_build_opener(handler):
        handlers.append(handler)
        return opener

    monkeypatch.setattr(cli, "build_opener", fake_build_opener)

    result = cli.submit_resource(
        {"id": "55555555-5555-4555-8555-555555555555"},
        "http://localhost:8080/api/v1/ingestion/resources",
        "local-test-key",
    )

    headers = {name.lower(): value for name, value in opener.request.header_items()}
    assert result == {"created": True}
    assert opener.request.get_method() == "POST"
    assert json.loads(opener.request.data.decode("utf-8"))["id"] == (
        "55555555-5555-4555-8555-555555555555"
    )
    assert headers["x-agentverse-ingestion-key"] == "local-test-key"
    assert opener.timeout == 10
    assert len(handlers) == 1
    assert isinstance(handlers[0], cli._RejectRedirects)


def test_requires_api_key_when_submitting(monkeypatch):
    monkeypatch.setattr(cli, "build_opener", lambda *_: pytest.fail("network must not be used"))

    with pytest.raises(ValueError, match="AGENTVERSE_INGESTION_API_KEY"):
        cli.submit_resource({}, "http://localhost:8080/ingestion", "")
