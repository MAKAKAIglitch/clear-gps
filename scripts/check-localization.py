#!/usr/bin/env python3
"""Validate Android string resource parity across the default and translated locales."""
from __future__ import annotations

import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path
from typing import Any

RESOURCE_ROOT = Path(__file__).resolve().parents[1] / "app" / "src" / "main" / "res"
DEFAULT_FILE = RESOURCE_ROOT / "values" / "strings.xml"
FORMAT_TOKEN = re.compile(r"%(?:[1-9][0-9]*\$)?[-#+ 0,(<]*[0-9]*(?:\.[0-9]+)?[a-zA-Z]")


def node_text(node: ET.Element) -> str:
    return "".join(node.itertext())


def parse_catalogue(path: Path) -> dict[str, tuple[str, Any]]:
    root = ET.parse(path).getroot()
    catalogue: dict[str, tuple[str, Any]] = {}
    for node in root:
        if node.tag not in {"string", "plurals", "string-array"}:
            continue
        name = node.attrib.get("name")
        if not name:
            continue
        if name in catalogue:
            raise ValueError(f"{path}: duplicate resource key {name}")
        if node.tag == "string":
            value: Any = node_text(node)
        elif node.tag == "plurals":
            value = {item.attrib.get("quantity", ""): node_text(item) for item in node}
        else:
            value = [node_text(item) for item in node]
        catalogue[name] = (node.tag, value)
    return catalogue


def format_signature(value: Any) -> Any:
    if isinstance(value, str):
        return tuple(sorted(FORMAT_TOKEN.findall(value)))
    if isinstance(value, dict):
        return tuple(sorted((quantity, format_signature(text)) for quantity, text in value.items()))
    if isinstance(value, list):
        return tuple(format_signature(item) for item in value)
    return ()


def main() -> int:
    try:
        default = parse_catalogue(DEFAULT_FILE)
        locale_files = sorted(RESOURCE_ROOT.glob("values-*/strings.xml"))
        if not locale_files:
            print("No translated strings.xml catalogues found.", file=sys.stderr)
            return 1
        errors: list[str] = []
        for path in locale_files:
            translated = parse_catalogue(path)
            # Android falls back to values/strings.xml for intentionally shared labels.
            missing = sorted(default.keys() - translated.keys() - {"settings_map_system", "beacondb_request_rate_limit", "beacondb_ble_not_supported", "beacondb_need_supported_signals"} - {key for key in default if key.startswith(("ui_", "a11y_"))})
            extra = sorted(translated.keys() - default.keys())
            if missing:
                errors.append(f"{path}: missing keys: {', '.join(missing)}")
            if extra:
                errors.append(f"{path}: unknown keys: {', '.join(extra)}")
            for key in sorted(default.keys() & translated.keys()):
                base_type, base_value = default[key]
                translated_type, translated_value = translated[key]
                if base_type != translated_type:
                    errors.append(f"{path}: resource type mismatch for {key}")
                    continue
                if format_signature(base_value) != format_signature(translated_value):
                    errors.append(f"{path}: format arguments mismatch for {key}")
        if errors:
            print("\n".join(errors), file=sys.stderr)
            return 1
        print(f"Localization resources OK: {len(default)} keys across {len(locale_files)} locale(s).")
        return 0
    except (ET.ParseError, OSError, ValueError) as error:
        print(f"Localization validation failed: {error}", file=sys.stderr)
        return 1


if __name__ == "__main__":
    raise SystemExit(main())
