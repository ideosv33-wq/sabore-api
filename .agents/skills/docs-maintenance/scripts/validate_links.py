#!/usr/bin/env python3
"""
Valida enlaces Markdown en la documentación principal de Sabore API.
Uso (desde la raíz del repo): python3 .agents/skills/docs-maintenance/scripts/validate_links.py
"""
from __future__ import annotations

import re
import sys
import unicodedata
from pathlib import Path

REPO_ROOT = Path(__file__).resolve().parents[4]
DEFAULT_FILES = [
    "AGENTS.md",
    "README.md",
    "docs/README.md",
    "docs/api.md",
    "docs/conventions.md",
    "docs/development.md",
    "docs/docker.md",
]
LINK_RE = re.compile(r"\[([^\]]*)\]\(([^)]+)\)")


def github_slug(text: str) -> str:
    text = re.sub(r"<[^>]+>", "", text)
    text = text.lower().strip()
    text = "".join(
        c for c in unicodedata.normalize("NFD", text) if unicodedata.category(c) != "Mn"
    )
    text = re.sub(r"[^\w\s-]", "", text)
    return re.sub(r"[\s_]+", "-", text).strip("-")


def heading_ids(content: str) -> set[str]:
    ids = set(re.findall(r'<a id="([^"]+)"', content))
    for line in content.splitlines():
        if line.startswith("#"):
            ids.add(github_slug(line.lstrip("#").strip()))
    return ids


def resolve_path(doc_path: Path, target: str) -> Path | None:
    path_part, sep, frag = target.partition("#")
    if path_part.startswith(("http://", "https://", "mailto:")):
        return None
    if path_part.startswith("<") and path_part.endswith(">"):
        return None
    if path_part == "" or path_part.startswith("#"):
        base = doc_path.parent
        resolved = doc_path if path_part == "" else doc_path
    else:
        base = doc_path.parent
        resolved = (base / path_part).resolve()
    if not resolved.is_file():
        return resolved
    return resolved


def validate_file(doc_path: Path) -> list[str]:
    errors: list[str] = []
    content = doc_path.read_text(encoding="utf-8")
    ids = heading_ids(content)

    for match in LINK_RE.finditer(content):
        label, target = match.group(1), match.group(2).strip()
        if target.startswith(("http://", "https://", "mailto:")):
            continue
        if target.startswith("<") and target.endswith(">"):
            continue

        path_part, _, frag = target.partition("#")
        if path_part == "" or (path_part.startswith("#") and not path_part[1:].startswith("/")):
            if frag and frag not in ids:
                errors.append(
                    f"{doc_path.relative_to(REPO_ROOT)}: ancla #{frag} no existe "
                    f"(enlace «{label}»)"
                )
            continue

        resolved = (doc_path.parent / path_part).resolve()
        try:
            resolved.relative_to(REPO_ROOT)
        except ValueError:
            errors.append(f"{doc_path.relative_to(REPO_ROOT)}: ruta fuera del repo: {target}")
            continue

        if not resolved.is_file() and not resolved.is_dir():
            errors.append(
                f"{doc_path.relative_to(REPO_ROOT)}: destino no encontrado: {target} "
                f"→ {resolved.relative_to(REPO_ROOT)}"
            )
            continue

        if frag and resolved.suffix == ".md":
            target_ids = heading_ids(resolved.read_text(encoding="utf-8"))
            if frag not in target_ids:
                errors.append(
                    f"{doc_path.relative_to(REPO_ROOT)}: ancla #{frag} no existe en "
                    f"{resolved.relative_to(REPO_ROOT)} (enlace «{label}»)"
                )

    return errors


def main() -> int:
    files = [REPO_ROOT / f for f in DEFAULT_FILES]
    all_errors: list[str] = []
    for doc in files:
        if not doc.is_file():
            all_errors.append(f"Falta archivo de documentación: {doc.relative_to(REPO_ROOT)}")
            continue
        all_errors.extend(validate_file(doc))

    if all_errors:
        print("Enlaces rotos o anclas inválidas:\n", file=sys.stderr)
        for err in all_errors:
            print(f"  - {err}", file=sys.stderr)
        return 1

    print(f"OK: {len(files)} archivos, enlaces válidos.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
