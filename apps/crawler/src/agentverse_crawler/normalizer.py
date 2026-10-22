"""Normalize discovered descriptors without executing them or contacting endpoints."""

from __future__ import annotations

import ipaddress
import re
import uuid
from typing import Any
from urllib.parse import urlsplit


class DescriptorError(ValueError):
    """Raised when a descriptor is malformed or unsafe to record."""


def validate_http_url(value: str, field_name: str = "url") -> str:
    """Validate URL syntax and reject clearly unsafe destinations.

    This validates metadata only. It is not an outbound-fetch security boundary:
    DNS answers, redirects, and connection-time destinations must also be checked
    by any future network fetcher.
    """
    if not isinstance(value, str) or not value.strip():
        raise DescriptorError(f"{field_name} must be a non-empty URL")

    parsed = urlsplit(value.strip())
    if parsed.scheme.lower() not in {"http", "https"}:
        raise DescriptorError(f"{field_name} must use http or https")
    if not parsed.hostname or parsed.username or parsed.password:
        raise DescriptorError(f"{field_name} must contain a host and no embedded credentials")

    hostname = parsed.hostname.rstrip(".").lower()
    if hostname == "localhost" or hostname.endswith((".localhost", ".local", ".internal")):
        raise DescriptorError(f"{field_name} cannot target a local host")

    try:
        address = ipaddress.ip_address(hostname)
    except ValueError:
        address = None
    if address is not None and not address.is_global:
        raise DescriptorError(f"{field_name} cannot target a non-public IP address")

    try:
        parsed.port
    except ValueError as exc:
        raise DescriptorError(f"{field_name} contains an invalid port") from exc

    return value.strip()


def _slug(value: str) -> str:
    value = re.sub(r"[^a-z0-9]+", "-", value.casefold()).strip("-")
    return value[:100] or "unnamed-resource"


def _capability_names(values: Any) -> list[str]:
    if not isinstance(values, list):
        return []
    names: list[str] = []
    for item in values:
        if isinstance(item, str):
            name = item.strip()
        elif isinstance(item, dict):
            name = str(item.get("name") or item.get("id") or "").strip()
        else:
            continue
        if name and name not in names:
            names.append(name[:160])
        if len(names) >= 100:
            break
    return names


def normalize_descriptor(payload: dict[str, Any], source_url: str) -> dict[str, Any]:
    """Convert a supported descriptor into the common AgentVerse resource model."""
    safe_source_url = validate_http_url(source_url, "source_url")
    if not isinstance(payload, dict):
        raise DescriptorError("descriptor root must be a JSON object")

    is_openapi = "openapi" in payload or "swagger" in payload
    is_a2a = isinstance(payload.get("skills"), list) and isinstance(payload.get("url"), str)
    is_mcp = (
        isinstance(payload.get("tools"), list)
        or "packages" in payload
        or "remotes" in payload
    )
    if not (is_openapi or is_a2a or is_mcp):
        raise DescriptorError(
            "unsupported descriptor: expected A2A Agent Card, MCP metadata, or OpenAPI"
        )

    name = payload.get("name")
    if not isinstance(name, str) or not name.strip():
        info = payload.get("info")
        name = info.get("title") if isinstance(info, dict) else None
    if not isinstance(name, str) or not name.strip():
        raise DescriptorError("descriptor must provide name or info.title")
    name = name.strip()[:200]

    description = payload.get("description")
    if not isinstance(description, str):
        info = payload.get("info")
        description = info.get("description", "") if isinstance(info, dict) else ""
    if not isinstance(description, str):
        description = ""
    description = description.strip()[:4000]

    capabilities: list[str] = []
    endpoint_url: str | None = None
    homepage_url: str | None = None

    if is_openapi:
        resource_type, protocol = "OPENAPI_API", "OPENAPI"
        servers = payload.get("servers", [])
        if isinstance(servers, list) and servers and isinstance(servers[0], dict):
            candidate = servers[0].get("url")
            if isinstance(candidate, str):
                endpoint_url = validate_http_url(candidate, "servers[0].url")

        paths = payload.get("paths", {})
        if isinstance(paths, dict):
            for path, operations in list(paths.items())[:100]:
                if not isinstance(operations, dict):
                    continue
                for method, operation in operations.items():
                    if method.lower() not in {"get", "post", "put", "patch", "delete"}:
                        continue
                    if not isinstance(operation, dict):
                        continue
                    label = operation.get("operationId") or f"{method.upper()} {path}"
                    capabilities.append(str(label)[:160])
                    if len(capabilities) >= 100:
                        break
                if len(capabilities) >= 100:
                    break
        homepage_url = safe_source_url

    elif is_a2a:
        resource_type, protocol = "A2A_AGENT", "A2A"
        endpoint_url = validate_http_url(payload["url"], "url")
        capabilities = _capability_names(payload["skills"])
        homepage_url = safe_source_url

    else:
        resource_type, protocol = "MCP_SERVER", "MCP"
        capabilities = _capability_names(payload.get("tools", []))
        repository = payload.get("repository")
        if isinstance(repository, dict):
            repository_url = repository.get("url")
            if isinstance(repository_url, str) and repository_url.startswith(("https://", "http://")):
                homepage_url = validate_http_url(repository_url, "repository.url")
        if homepage_url is None:
            homepage_url = safe_source_url

    resource_id = str(uuid.uuid5(uuid.NAMESPACE_URL, f"{resource_type}:{safe_source_url}:{name}"))
    return {
        "id": resource_id,
        "slug": _slug(name),
        "name": name,
        "description": description,
        "resourceType": resource_type,
        "provider": "UNKNOWN",
        "protocol": protocol,
        "homepageUrl": homepage_url,
        "endpointUrl": endpoint_url,
        "sourceUrl": safe_source_url,
        "capabilities": capabilities,
        "verificationStatus": "DISCOVERED",
    }
