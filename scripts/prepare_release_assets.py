#!/usr/bin/env python3
"""Fail-closed metadata and release asset checks; never build or sign an APK."""
import argparse
import hashlib
import json
import re
import shutil
import subprocess
import sys
from pathlib import Path

PACKAGE = "studio.latanvillegas.openradio"
MARKER = f"<!-- openradio-package:{PACKAGE} -->"


def require(condition, message):
    if not condition:
        raise ValueError(message)


def version(tag):
    match = re.fullmatch(r"v([1-9][0-9]{0,2})\.(0|[1-9][0-9]{0,2})\.(0|[1-9][0-9]{0,2})", tag)
    require(match is not None, "Invalid release tag")
    major, minor, patch = map(int, match.groups())
    return tag[1:], str(major * 1000000 + minor * 1000 + patch)


def check_badging(output, tag):
    name, code = version(tag)
    lines = output.splitlines()
    packages = [line for line in lines if line.startswith("package:")]
    require(len(packages) == 1, "Expected exactly one package metadata line")
    for key, expected in (("name", PACKAGE), ("versionCode", code), ("versionName", name)):
        values = re.findall(r"(?:^|\s)" + key + r"='([^']*)'", packages[0])
        require(values == [expected], f"Invalid package {key}: expected {expected}")
        print(f"PASS: package {key} = {expected}")
    for key, expected in (("sdkVersion", "24"), ("targetSdkVersion", "35")):
        values = [line for line in lines if line.startswith(key + ":")]
        require(values == [f"{key}:'{expected}'"], f"Invalid {key}: expected {expected}")
        print(f"PASS: {key} = {expected}")
    require(not any(line.startswith("application-debuggable") for line in lines), "APK is debuggable")
    print("PASS: APK is not debuggable")


def digest(path):
    with path.open("rb") as handle:
        return hashlib.file_digest(handle, "sha256").hexdigest()


def release_notes(root, tag):
    _, code = version(tag)
    notes = []
    for locale, heading in (("es-ES", "Español"), ("en-US", "English")):
        text = (root / "fastlane/metadata/android" / locale / "changelogs" / f"{code}.txt").read_text(encoding="utf-8").strip()
        require(bool(text), f"Empty changelog: {locale}")
        notes.append(f"## {heading}\n\n{text}\n")
    return MARKER + "\n\n" + "\n".join(notes)


def asset_paths(dist, tag):
    version(tag)
    apk = dist / f"OpenRadio-{tag}.apk"
    return apk, dist / (apk.name + ".sha256")


def check_local(dist, tag):
    apk, checksum = asset_paths(dist, tag)
    notes = dist / "RELEASE-NOTES.md"
    require({p.name for p in dist.iterdir()} == {apk.name, checksum.name, notes.name}, "Unexpected release staging files")
    require(all(p.is_file() and not p.is_symlink() and p.stat().st_size > 0 for p in (apk, checksum, notes)), "Missing or empty release file")
    require(checksum.read_text(encoding="ascii") == f"{digest(apk)}  {apk.name}\n", "APK SHA-256 file does not match APK")
    print(f"PASS: exactly one APK; SHA-256 {digest(apk)}")
    return apk, checksum


def prepare(root, apk, dist, tag, aapt):
    version(tag)
    require(apk.is_file() and apk.stat().st_size > 0, "Missing or empty signed APK")
    require(list(apk.parent.glob("*.apk")) == [apk], "Expected exactly one release APK")
    output = subprocess.run([str(aapt), "dump", "badging", str(apk)], check=True, text=True, capture_output=True)
    check_badging(output.stdout, tag)
    notes = release_notes(root, tag)
    dist.mkdir(exist_ok=False)
    target, checksum = asset_paths(dist, tag)
    shutil.copyfile(apk, target)
    require(digest(apk) == digest(target), "Staged APK differs from verified APK")
    checksum.write_text(f"{digest(target)}  {target.name}\n", encoding="ascii")
    (dist / "RELEASE-NOTES.md").write_text(notes, encoding="utf-8")
    check_local(dist, tag)


def check_draft(release, dist, tag, commit):
    apk, checksum = check_local(dist, tag)
    require(release.get("tag_name") == tag, "Draft tag mismatch")
    require(release.get("target_commitish") == commit, "Draft commit mismatch")
    require(release.get("draft") is True and release.get("prerelease") is False, "Expected unpublished stable draft")
    notes = (dist / "RELEASE-NOTES.md").read_text(encoding="utf-8").strip()
    require((release.get("body") or "").startswith(notes), "Draft release notes mismatch")
    assets = release.get("assets") or []
    require(len(assets) == 2 and {a.get("name") for a in assets} == {apk.name, checksum.name}, "Draft must contain exactly APK and SHA-256 assets")
    for path in (apk, checksum):
        asset = next(a for a in assets if a["name"] == path.name)
        require(asset.get("state") == "uploaded", f"Asset not uploaded: {path.name}")
        require(asset.get("size") == path.stat().st_size, f"Asset size mismatch: {path.name}")
        require(asset.get("digest") == "sha256:" + digest(path), f"Asset SHA-256 mismatch: {path.name}")
    print("PASS: draft commit, bilingual notes and both uploaded asset digests")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--tag", required=True)
    parser.add_argument("--dist", type=Path, default=Path("dist"))
    mode = parser.add_mutually_exclusive_group(required=True)
    mode.add_argument("--apk", type=Path)
    mode.add_argument("--draft-json", type=Path)
    parser.add_argument("--aapt", type=Path)
    parser.add_argument("--commit")
    args = parser.parse_args()
    try:
        if args.apk:
            require(args.aapt is not None, "Missing aapt path")
            prepare(Path.cwd(), args.apk, args.dist, args.tag, args.aapt)
        else:
            require(re.fullmatch(r"[a-f0-9]{40}", args.commit or "") is not None, "Invalid expected commit")
            check_draft(json.loads(args.draft_json.read_text(encoding="utf-8")), args.dist, args.tag, args.commit)
    except (ValueError, OSError, subprocess.CalledProcessError) as exc:
        print(f"RELEASE BLOCKED: {exc}", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
