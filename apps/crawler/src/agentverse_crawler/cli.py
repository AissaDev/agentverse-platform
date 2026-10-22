"""CLI that normalizes a local JSON descriptor into the registry model."""

from __future__ import annotations

import argparse
import json
import sys
from pathlib import Path

from agentverse_crawler.normalizer import DescriptorError, normalize_descriptor


def main() -> int:
    parser = argparse.ArgumentParser(
        description="Normalize a local A2A, MCP, or OpenAPI JSON descriptor."
    )
    parser.add_argument("input", type=Path, help="Path to a JSON descriptor file")
    parser.add_argument("--source-url", required=True, help="Public URL where the descriptor was found")
    args = parser.parse_args()

    try:
        payload = json.loads(args.input.read_text(encoding="utf-8"))
        normalized = normalize_descriptor(payload, args.source_url)
    except (OSError, json.JSONDecodeError, DescriptorError) as exc:
        print(f"agentverse-normalize: {exc}", file=sys.stderr)
        return 2

    print(json.dumps(normalized, ensure_ascii=False, indent=2))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
