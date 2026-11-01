"""CLI that normalizes a local JSON descriptor and can submit it to AgentVerse."""

from __future__ import annotations

import argparse
import json
import os
import sys
from pathlib import Path
from urllib.error import HTTPError, URLError
from urllib.parse import urlsplit
from urllib.request import HTTPRedirectHandler, Request, build_opener

from agentverse_crawler.normalizer import DescriptorError, normalize_descriptor


class _RejectRedirects(HTTPRedirectHandler):
    """Prevent the ingestion credential from being forwarded to a redirect target."""

    def redirect_request(self, request, file_pointer, code, message, headers, new_url):
        return None


def validate_registry_api_url(value: str) -> str:
    """Allow HTTPS registry URLs, plus loopback HTTP for local development."""
    try:
        parsed = urlsplit(value)
        hostname = parsed.hostname
        valid_scheme = parsed.scheme.lower() in {"http", "https"}
        has_credentials = parsed.username is not None or parsed.password is not None
        valid_port = parsed.port is None or 1 <= parsed.port <= 65535
    except ValueError as exception:
        raise ValueError("registry API URL is malformed") from exception

    if not valid_scheme or not hostname or has_credentials or not valid_port:
        raise ValueError("registry API URL must be a valid HTTP(S) URL without embedded credentials")

    loopback_hosts = {"localhost", "127.0.0.1", "::1"}
    if parsed.scheme.lower() != "https" and hostname.lower() not in loopback_hosts:
        raise ValueError("registry API URLs must use HTTPS, except for localhost development")

    return value


def submit_resource(resource: dict, api_url: str, api_key: str) -> dict:
    """Submit a normalized resource without following redirects or exposing the API key."""
    target_url = validate_registry_api_url(api_url)
    if not api_key or not api_key.strip():
        raise ValueError("AGENTVERSE_INGESTION_API_KEY is required when --api-url is used")

    request = Request(
        target_url,
        data=json.dumps(resource, ensure_ascii=False).encode("utf-8"),
        headers={
            "Content-Type": "application/json",
            "Accept": "application/json",
            "X-AgentVerse-Ingestion-Key": api_key,
        },
        method="POST",
    )

    try:
        opener = build_opener(_RejectRedirects())
        with opener.open(request, timeout=10) as response:
            raw_body = response.read(65537)
            if len(raw_body) > 65536:
                raise RuntimeError("registry API response exceeded the 64 KiB limit")
    except HTTPError as exception:
        detail = exception.read(1024).decode("utf-8", errors="replace")
        raise RuntimeError(f"registry API returned HTTP {exception.code}: {detail}") from exception
    except URLError as exception:
        raise RuntimeError(f"could not reach registry API: {exception.reason}") from exception
    except TimeoutError as exception:
        raise RuntimeError("registry API request timed out") from exception

    try:
        return json.loads(raw_body.decode("utf-8"))
    except (UnicodeDecodeError, json.JSONDecodeError) as exception:
        raise RuntimeError("registry API returned an invalid JSON response") from exception


def main() -> int:
    parser = argparse.ArgumentParser(
        description="Normalize a local A2A, MCP, or OpenAPI JSON descriptor."
    )
    parser.add_argument("input", type=Path, help="Path to a JSON descriptor file")
    parser.add_argument("--source-url", required=True, help="Public URL where the descriptor was found")
    parser.add_argument(
        "--api-url",
        help="Optional AgentVerse ingestion endpoint, e.g. http://localhost:8080/api/v1/ingestion/resources",
    )
    args = parser.parse_args()

    try:
        payload = json.loads(args.input.read_text(encoding="utf-8"))
        normalized = normalize_descriptor(payload, args.source_url)
        if args.api_url:
            api_key = os.environ.get("AGENTVERSE_INGESTION_API_KEY", "")
            result = submit_resource(normalized, args.api_url, api_key)
            print(json.dumps(result, ensure_ascii=False, indent=2))
        else:
            print(json.dumps(normalized, ensure_ascii=False, indent=2))
    except (OSError, json.JSONDecodeError, DescriptorError, ValueError, RuntimeError) as exc:
        print(f"agentverse-normalize: {exc}", file=sys.stderr)
        return 2

    return 0


if __name__ == "__main__":
    raise SystemExit(main())
