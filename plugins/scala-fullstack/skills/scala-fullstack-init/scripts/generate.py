#!/usr/bin/env python3
"""Generate a Scala 3 / Scala.js full-stack sbt project from the bundled template.

Standard library only. Usage:

    python3 generate.py --name "Todo App" --package com.acme.todo \
        --features laminar,tapir,magnum --dir ./todo-app

    python3 generate.py --list-features

Template language (see references/template-language.md):
  * {{key}}            placeholder (name, projectId, package, organization,
                       v.<maven version key>, npm.<npm version key>)
  * __pkg__            path segment replaced by the package path (com/acme/todo)
  * @when EXPR         first line of a file: file is only generated if EXPR holds
  * @if EXPR / @elif EXPR / @else / @end   line-level conditional blocks
Directives are written behind the file's comment marker: //, #, -- or <!-- -->.
"""

from __future__ import annotations

import argparse
import json
import os
import re
import stat
import sys
from pathlib import Path

SKILL_DIR = Path(__file__).resolve().parent.parent
TEMPLATE_DIR = SKILL_DIR / "assets" / "template"
VERSIONS_FILE = SKILL_DIR / "assets" / "versions.json"

FEATURES: dict[str, dict] = {
    "laminar": {
        "requires": [],
        "conflicts": [],
        "desc": "Laminar reactive UI + frontroute routing (otherwise plain scala-js-dom)",
    },
    "ui5": {
        "requires": ["laminar"],
        "conflicts": ["webawesome"],
        "desc": "SAP UI5 web components + laminar-form-derivation-ui5",
    },
    "webawesome": {
        "requires": ["laminar"],
        "conflicts": ["ui5"],
        "desc": "WebAwesome web components (webawesome-laminar) + laminar-form-derivation-webawesome",
    },
    "tapir": {
        "requires": ["laminar"],
        "conflicts": [],
        "desc": "zio-tapir-laminar: shared Tapir endpoints called from Laminar, BaseController on the server",
    },
    "magnum": {
        "requires": [],
        "conflicts": [],
        "desc": "zio-magnum persistence on PostgreSQL, Flyway migrations, ports & adapters modules, docker-compose",
    },
    "auth": {
        "requires": ["tapir"],
        "conflicts": [],
        "desc": "Login/password authentication: signup, login, JWT bearer, secured endpoints and pages",
    },
    "otel": {
        "requires": [],
        "conflicts": [],
        "desc": "OpenTelemetry: tracing + metrics for ZIO, Tapir (and Magnum)",
    },
    "docker": {
        "requires": [],
        "conflicts": [],
        "desc": "Docker image packaging with sbt-native-packager",
    },
    "threejs": {
        "requires": ["laminar"],
        "conflicts": [],
        "desc": "Three.js (threesjs facade) with a spinning-cube component",
    },
}

ALIASES = {
    "zio-tapir-laminar": "tapir",
    "zio-laminar-tapir": "tapir",
    "zio-tapir": "tapir",
    "tapir-laminar": "tapir",
    "zio-magnum": "magnum",
    "postgres": "magnum",
    "postgresql": "magnum",
    "database": "magnum",
    "db": "magnum",
    "basic-auth": "auth",
    "basic-authentication": "auth",
    "authentication": "auth",
    "jwt": "auth",
    "login": "auth",
    "opentelemetry": "otel",
    "telemetry": "otel",
    "three": "threejs",
    "three.js": "threejs",
    "web-awesome": "webawesome",
    "wa": "webawesome",
    "ui5-webcomponents": "ui5",
    "sap-ui5": "ui5",
}

DIRECTIVE = re.compile(r"^\s*(?://|#|--|<!--)\s*@(if|elif|else|end|when)\b\s*(.*?)\s*(?:-->)?\s*$")
PLACEHOLDER = re.compile(r"\{\{\s*([A-Za-z0-9_.\-]+)\s*\}\}")
TOKEN = re.compile(r"\s*(&&|\|\||!|\(|\)|[A-Za-z_][A-Za-z0-9_]*)")
BINARY_SUFFIXES = {".png", ".jpg", ".jpeg", ".gif", ".ico", ".glb", ".woff", ".woff2"}


class TemplateError(Exception):
    pass


def normalize_features(raw: list[str]) -> tuple[set[str], list[str]]:
    """Resolve aliases and transitive requirements. Returns (features, notes)."""
    notes: list[str] = []
    selected: set[str] = set()
    for item in raw:
        name = item.strip().lower()
        if not name:
            continue
        name = ALIASES.get(name, name)
        if name not in FEATURES:
            raise SystemExit(f"Unknown feature '{item}'. Run with --list-features to see the options.")
        selected.add(name)

    changed = True
    while changed:
        changed = False
        for feature in sorted(selected):
            for req in FEATURES[feature]["requires"]:
                if req not in selected:
                    selected.add(req)
                    notes.append(f"'{feature}' requires '{req}': added it.")
                    changed = True

    for feature in sorted(selected):
        for conflict in FEATURES[feature]["conflicts"]:
            if conflict in selected:
                raise SystemExit(f"Features '{feature}' and '{conflict}' cannot be combined: pick one.")
    return selected, notes


def flags_for(features: set[str]) -> dict[str, bool]:
    flags = {name: name in features for name in FEATURES}
    flags["components"] = flags["ui5"] or flags["webawesome"]
    flags["forms"] = flags["auth"] or flags["components"]
    flags["backendDomain"] = flags["magnum"] or flags["auth"]
    # With a database but no users table, a Todo example shows every layer.
    flags["todo"] = flags["magnum"] and not flags["auth"]
    return flags


def eval_expr(expr: str, flags: dict[str, bool], where: str) -> bool:
    pos = 0
    py: list[str] = []
    while pos < len(expr):
        m = TOKEN.match(expr, pos)
        if not m:
            raise TemplateError(f"{where}: cannot parse condition '{expr}'")
        tok = m.group(1)
        pos = m.end()
        if tok == "&&":
            py.append(" and ")
        elif tok == "||":
            py.append(" or ")
        elif tok == "!":
            py.append(" not ")
        elif tok in "()":
            py.append(tok)
        else:
            if tok not in flags:
                raise TemplateError(f"{where}: unknown flag '{tok}' in condition '{expr}'")
            py.append(str(flags[tok]))
    if not py:
        raise TemplateError(f"{where}: empty condition")
    return bool(eval("".join(py), {"__builtins__": {}}, {}))


def render(text: str, flags: dict[str, bool], ctx: dict[str, str], where: str) -> str | None:
    """Return the rendered text, or None when an @when directive excludes the file."""
    lines = text.splitlines(keepends=True)
    out: list[str] = []
    # Each frame: [parent_active, branch_taken, active]
    stack: list[list[bool]] = []
    active = True
    for lineno, line in enumerate(lines, 1):
        m = DIRECTIVE.match(line)
        if m:
            kind, expr = m.group(1), m.group(2)
            loc = f"{where}:{lineno}"
            if kind == "when":
                if lineno != 1:
                    raise TemplateError(f"{loc}: @when must be on the first line")
                if not eval_expr(expr, flags, loc):
                    return None
            elif kind == "if":
                cond = active and eval_expr(expr, flags, loc)
                stack.append([active, cond, cond])
                active = cond
            elif kind == "elif":
                if not stack:
                    raise TemplateError(f"{loc}: @elif without @if")
                frame = stack[-1]
                cond = frame[0] and not frame[1] and eval_expr(expr, flags, loc)
                frame[1] = frame[1] or cond
                frame[2] = cond
                active = cond
            elif kind == "else":
                if not stack:
                    raise TemplateError(f"{loc}: @else without @if")
                frame = stack[-1]
                cond = frame[0] and not frame[1]
                frame[1] = True
                frame[2] = cond
                active = cond
            elif kind == "end":
                if not stack:
                    raise TemplateError(f"{loc}: @end without @if")
                frame = stack.pop()
                active = frame[0]
            continue
        if active:
            out.append(line)
    if stack:
        raise TemplateError(f"{where}: unclosed @if")

    rendered = "".join(out)

    def substitute(m: re.Match) -> str:
        key = m.group(1)
        if key not in ctx:
            raise TemplateError(f"{where}: unknown placeholder '{{{{{key}}}}}'")
        return ctx[key]

    rendered = PLACEHOLDER.sub(substitute, rendered)
    # Removing blocks leaves runs of blank lines: keep at most one.
    rendered = re.sub(r"\n[ \t]*\n(?:[ \t]*\n)+", "\n\n", rendered)
    return rendered


def fix_json(text: str) -> str:
    return re.sub(r",(\s*[}\]])", r"\1", text)


def to_project_id(name: str) -> str:
    pid = re.sub(r"[^a-z0-9]+", "-", name.lower()).strip("-")
    return pid or "app"


def build_context(args, versions: dict) -> dict[str, str]:
    package = args.package
    if not re.fullmatch(r"[a-z_][a-z0-9_]*(\.[a-z_][a-z0-9_]*)*", package):
        raise SystemExit(f"Invalid package '{package}': use lowercase dotted identifiers, e.g. com.example.myapp")
    reserved = {"type", "object", "class", "trait", "val", "var", "def", "import", "package", "given", "enum", "export", "then", "match", "case", "new", "this"}
    bad = [seg for seg in package.split(".") if seg in reserved]
    if bad:
        raise SystemExit(f"Package segment(s) {bad} are Scala keywords: choose another package name.")
    organization = args.organization or (package.rsplit(".", 1)[0] if "." in package else package)
    project_id = args.project_id or to_project_id(args.name)
    ctx = {
        "name": args.name,
        "projectId": project_id,
        "dbName": project_id.replace("-", "_"),
        "package": package,
        "packagePath": package.replace(".", "/"),
        "organization": organization,
    }
    for key, entry in versions.get("maven", {}).items():
        ctx[f"v.{key}"] = entry["version"]
    for key, entry in versions.get("npm", {}).items():
        ctx[f"npm.{key}"] = entry["version"]
    for key, value in versions.get("other", {}).items():
        ctx[f"o.{key}"] = value["version"]
    return ctx


def generate(args) -> int:
    versions = json.loads(Path(args.versions or VERSIONS_FILE).read_text())
    raw = [f for part in (args.features or "").split(",") for f in [part]]
    features, notes = normalize_features(raw)
    flags = flags_for(features)
    ctx = build_context(args, versions)

    target = Path(args.dir or ctx["projectId"]).expanduser().resolve()
    if target.exists() and any(target.iterdir()) and not args.force and not args.dry_run:
        raise SystemExit(f"Target directory {target} exists and is not empty (use --force to write into it).")

    written: list[str] = []
    for src in sorted(TEMPLATE_DIR.rglob("*")):
        if src.is_dir():
            continue
        rel = src.relative_to(TEMPLATE_DIR).as_posix()
        out_rel = rel.replace("__pkg__", ctx["packagePath"]).replace("__projectId__", ctx["projectId"])
        if src.name == ".DS_Store":
            continue
        if src.suffix.lower() in BINARY_SUFFIXES:
            content_bytes = src.read_bytes()
            if not args.dry_run:
                dest = target / out_rel
                dest.parent.mkdir(parents=True, exist_ok=True)
                dest.write_bytes(content_bytes)
            written.append(out_rel)
            continue
        text = src.read_text()
        rendered = render(text, flags, ctx, rel)
        if rendered is None:
            continue
        if out_rel.endswith(".json"):
            rendered = fix_json(rendered)
            try:
                json.loads(rendered)
            except json.JSONDecodeError as e:
                raise TemplateError(f"{rel}: rendered JSON is invalid: {e}")
        if not rendered.strip() and not src.name == ".gitkeep":
            continue
        written.append(out_rel)
        if args.dry_run:
            continue
        dest = target / out_rel
        dest.parent.mkdir(parents=True, exist_ok=True)
        dest.write_text(rendered)
        if dest.suffix in {".sh", ".sc"}:
            dest.chmod(dest.stat().st_mode | stat.S_IXUSR | stat.S_IXGRP | stat.S_IXOTH)

    summary = {
        "target": str(target),
        "dry_run": bool(args.dry_run),
        "name": ctx["name"],
        "projectId": ctx["projectId"],
        "package": ctx["package"],
        "features": sorted(features),
        "notes": notes,
        "files": written,
    }
    print(json.dumps(summary, indent=2))
    return 0


def list_features() -> int:
    width = max(len(f) for f in FEATURES)
    print("Always included: sbt multi-module build (domain, shared, backend/server, client), Scala 3,")
    print("Scala.js + Vite, ZIO + zio-http + Tapir server with /api/health and Swagger, sbt-fullstack-js,")
    print("scalafmt/scalafix, AGENTS.md.\n")
    print("Optional features:")
    for name, meta in FEATURES.items():
        extra = []
        if meta["requires"]:
            extra.append("requires " + ", ".join(meta["requires"]))
        if meta["conflicts"]:
            extra.append("excludes " + ", ".join(meta["conflicts"]))
        suffix = f"  [{'; '.join(extra)}]" if extra else ""
        print(f"  {name.ljust(width)}  {meta['desc']}{suffix}")
    print("\nAliases: " + ", ".join(f"{k}->{v}" for k, v in sorted(ALIASES.items())))
    return 0


def main(argv: list[str] | None = None) -> int:
    p = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    p.add_argument("--name", help="Human readable project name, e.g. 'Todo App'")
    p.add_argument("--package", help="Base Scala package, e.g. com.acme.todo")
    p.add_argument("--organization", help="sbt organization (default: package without its last segment)")
    p.add_argument("--project-id", help="kebab-case id (default: derived from --name)")
    p.add_argument("--features", default="", help="Comma separated features (see --list-features)")
    p.add_argument("--dir", help="Target directory (default: ./<projectId>)")
    p.add_argument("--versions", help="Alternative versions.json")
    p.add_argument("--force", action="store_true", help="Write into a non-empty directory")
    p.add_argument("--dry-run", action="store_true", help="Only list the files that would be generated")
    p.add_argument("--list-features", action="store_true", help="Print the available features and exit")
    args = p.parse_args(argv)

    if args.list_features:
        return list_features()
    if not args.name or not args.package:
        p.error("--name and --package are required")
    try:
        return generate(args)
    except TemplateError as e:
        print(f"Template error: {e}", file=sys.stderr)
        return 2


if __name__ == "__main__":
    sys.exit(main())
