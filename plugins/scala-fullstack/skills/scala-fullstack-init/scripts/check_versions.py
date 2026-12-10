#!/usr/bin/env python3
"""Compare the pinned versions of assets/versions.json with the latest releases.

Queries Maven Central (maven-metadata.xml) and the npm registry. Standard
library only; needs network access.

    python3 check_versions.py                 # report
    python3 check_versions.py --write OUT     # write an updated versions.json to OUT

Pre-releases (M, RC, alpha, beta...) are ignored unless the pinned version is
itself a pre-release. Newer versions are not guaranteed to compile together:
regenerate and run `sbt compile` before trusting an updated file.
"""

from __future__ import annotations

import argparse
import json
import re
import sys
import urllib.request
import xml.etree.ElementTree as ET
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

VERSIONS_FILE = Path(__file__).resolve().parent.parent / "assets" / "versions.json"
PRERELEASE = re.compile(r"(?i)(-|\.)(m\d|rc|alpha|beta|snapshot|preview)")


def is_prerelease(version: str) -> bool:
    return bool(PRERELEASE.search(version))


def version_key(version: str):
    parts = re.split(r"[.\-+]", version.lstrip("^~"))
    return [(0, int(p)) if p.isdigit() else (-1, p) for p in parts]


def fetch(url: str) -> bytes:
    req = urllib.request.Request(url, headers={"User-Agent": "scala-fullstack-init-version-check"})
    with urllib.request.urlopen(req, timeout=20) as resp:
        return resp.read()


def latest_maven(coord: str, current: str) -> str | None:
    group, artifact = coord.split(":")
    url = f"https://repo1.maven.org/maven2/{group.replace('.', '/')}/{artifact}/maven-metadata.xml"
    root = ET.fromstring(fetch(url))
    versions = [v.text for v in root.iter("version") if v.text]
    if not is_prerelease(current):
        versions = [v for v in versions if not is_prerelease(v)]
    return max(versions, key=version_key) if versions else None


def latest_npm(package: str, current: str) -> str | None:
    data = json.loads(fetch(f"https://registry.npmjs.org/{package}"))
    versions = list(data.get("versions", {}).keys())
    if not is_prerelease(current):
        versions = [v for v in versions if not is_prerelease(v)]
    return max(versions, key=version_key) if versions else None


def main() -> int:
    p = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    p.add_argument("--versions", default=str(VERSIONS_FILE))
    p.add_argument("--write", metavar="OUT", help="Write an updated copy of versions.json")
    args = p.parse_args()

    data = json.loads(Path(args.versions).read_text())
    jobs = []
    for key, entry in data.get("maven", {}).items():
        jobs.append(("maven", key, entry, lambda e=entry: latest_maven(e["coord"], e["version"])))
    for key, entry in data.get("npm", {}).items():
        jobs.append(("npm", key, entry, lambda e=entry: latest_npm(e["package"], e["version"])))

    def run(job):
        section, key, entry, fn = job
        try:
            return section, key, entry, fn(), None
        except Exception as e:  # network or metadata problems are reported, not fatal
            return section, key, entry, None, str(e)

    outdated = 0
    with ThreadPoolExecutor(max_workers=8) as pool:
        for section, key, entry, latest, error in pool.map(run, jobs):
            current = entry["version"]
            prefix = current[0] if current[:1] in "^~" else ""
            if error:
                print(f"?  {section:5} {key:28} {current:16} (lookup failed: {error})")
                continue
            if latest and version_key(latest) > version_key(current):
                outdated += 1
                print(f"↑  {section:5} {key:28} {current:16} -> {latest}")
                entry["version"] = prefix + latest
            else:
                print(f"=  {section:5} {key:28} {current}")

    print(f"\n{outdated} newer version(s) found.")
    if args.write:
        Path(args.write).write_text(json.dumps(data, indent=2) + "\n")
        print(f"Updated copy written to {args.write}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
