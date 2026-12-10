#!/usr/bin/env python3
"""Refresh the bundled Alpine rootfs and its generated metadata."""
import argparse
import hashlib
import json
import os
import posixpath
import re
import shutil
import tarfile
import tempfile
from pathlib import Path

WANT = ["python3", "nodejs", "npm", "py3-pillow", "py3-pypdf", "tzdata", "py3-pip", "py3-setuptools", "py3-wheel", "py3-packaging", "poppler-utils", "font-wqy-zenhei", "fontconfig", "curl", "unzip", "zip", "git", "jq"]

ROOT = Path(__file__).resolve().parents[2]
ASSETS = ROOT / "app/src/main/assets"
ARCHIVE = ASSETS / "runtime/rootfs.tar.xz"
MANIFEST = ASSETS / "runtime/packages.json"
LAUNCHER = ASSETS / "sandbox/alvis"
KOTLIN = ROOT / "app/src/main/java/com/alvis/assistant/cap/sandbox/BundledRuntime.kt"

def installed_packages(db):
    result = {}
    current = None
    for line in db.splitlines():
        if line.startswith("P:"):
            current = {"P": line[2:]}
            result[current["P"]] = current
        elif current is not None and len(line) > 2 and line[1] == ":":
            current[line[0]] = line[2:]
    return result

def safe_extract_filter(member, destination):
    if member.issym():
        target = member.linkname
        if target.startswith("/"):
            target = posixpath.normpath(target.lstrip("/"))
            if target == ".." or target.startswith("../"):
                raise ValueError("Symlink escapes rootfs: " + member.name)
            member.linkname = posixpath.relpath(
                target, posixpath.dirname(member.name) or "."
            )
        else:
            resolved = posixpath.normpath(
                posixpath.join(posixpath.dirname(member.name), target)
            )
            if resolved == ".." or resolved.startswith("../"):
                raise ValueError("Symlink escapes rootfs: " + member.name)
    elif member.islnk():
        target = member.linkname.lstrip("/")
        target = posixpath.normpath(target)
        if target == ".." or target.startswith("../"):
            raise ValueError("Hardlink escapes rootfs: " + member.name)
        member.linkname = target
    return tarfile.data_filter(member, destination)

def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--check", action="store_true",
                        help="validate inputs without changing generated files")
    args = parser.parse_args()

    for path in (ARCHIVE, MANIFEST, LAUNCHER, KOTLIN):
        if not path.is_file():
            raise SystemExit("Missing required input: " + str(path))

    old_manifest = json.loads(MANIFEST.read_text(encoding="utf-8"))
    old_records = {x["name"]: x for x in old_manifest["packages"]}
    with tempfile.TemporaryDirectory(prefix="alvis-rootfs-") as temp:
        rootfs = Path(temp) / "rootfs"
        rootfs.mkdir()
        with tarfile.open(ARCHIVE, "r:xz") as src:
            src.extractall(rootfs, filter=safe_extract_filter)

        db_path = rootfs / "lib/apk/db/installed"
        world_path = rootfs / "etc/apk/world"
        release_path = rootfs / "etc/alpine-release"
        if not db_path.is_file() or not world_path.is_file() or not release_path.is_file():
            raise SystemExit("Archive is missing required Alpine metadata.")

        db = installed_packages(db_path.read_text(encoding="utf-8", errors="replace"))
        missing = [name for name in WANT if name not in db]
        if missing:
            raise SystemExit("Packages missing from installed database: " + ", ".join(missing))

        launcher = rootfs / "usr/local/bin/alvis"
        launcher.parent.mkdir(parents=True, exist_ok=True)
        shutil.copyfile(LAUNCHER, launcher)
        launcher.chmod(0o755)
        old_alvis = rootfs / "usr/local/bin/alvis"
        if old_alvis.exists() or old_alvis.is_symlink():
            old_alvis.unlink()

        alpine = release_path.read_text().strip()
        records = []
        for name in sorted(db):
            fields = db[name]
            record = dict(old_records.get(name, {}))
            record["name"] = name
            record["version"] = fields.get("V", record.get("version", ""))
            if "L" in fields:
                record["license"] = fields["L"]
            if "o" in fields:
                record["origin"] = fields["o"]
            if "U" in fields:
                record.setdefault("url", fields["U"])
            records.append(record)

        if args.check:
            print("Rootfs checks passed.")
            print("Alpine:", alpine)
            print("Installed packages:", len(records))
            print("ALVIS launcher prepared:", launcher.is_file())
            return

        temp_archive = ARCHIVE.with_suffix(".tar.xz.tmp")
        temp_manifest = MANIFEST.with_suffix(".json.tmp")
        temp_kotlin = KOTLIN.with_suffix(".kt.tmp")
        try:
            with tarfile.open(temp_archive, "w:xz", preset=6) as out:
                for item in sorted(rootfs.rglob("*")):
                    out.add(item, arcname=item.relative_to(rootfs).as_posix(),
                            recursive=False)

            digest = hashlib.sha256(temp_archive.read_bytes()).hexdigest()
            byte_count = temp_archive.stat().st_size
            with tarfile.open(temp_archive, "r:xz") as check:
                members = check.getmembers()
                file_bytes = sum(x.size for x in members if x.isfile())
                entry_count = len(members)

            version = alpine + "-" + digest[:12]
            manifest = {
                "version": version,
                "alpine": alpine,
                "packages": records,
            }
            temp_manifest.write_text(
                json.dumps(manifest, ensure_ascii=False, indent=2) + "\n",
                encoding="utf-8",
            )

            source = KOTLIN.read_text(encoding="utf-8")
            values = {
                "VERSION": version,
                "SHA256": digest,
                "BYTES": str(byte_count) + "L",
                "FILE_BYTES": str(file_bytes) + "L",
                "ENTRIES": str(entry_count),
            }
            for key, value in values.items():
                pattern = r'(const val ' + key + r'\s*=\s*)("[^"]*"|\d+L?)'
                source, count = re.subn(pattern, lambda m: m.group(1) + (
                    '"' + value + '"' if key in ("VERSION", "SHA256") else value
                ), source, count=1)
                if count != 1:
                    raise SystemExit("Could not update BundledRuntime." + key)
            temp_kotlin.write_text(source, encoding="utf-8")

            os.replace(temp_archive, ARCHIVE)
            os.replace(temp_manifest, MANIFEST)
            os.replace(temp_kotlin, KOTLIN)
            print("Runtime archive and metadata refreshed.")
            print("Version:", version)
            print("SHA-256:", digest)
            print("Archive bytes:", byte_count)
            print("Uncompressed file bytes:", file_bytes)
            print("Archive entries:", entry_count)
        finally:
            for path in (temp_archive, temp_manifest, temp_kotlin):
                if path.exists():
                    path.unlink()

if __name__ == "__main__":
    main()
