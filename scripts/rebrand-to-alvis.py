#!/usr/bin/env python3
"""Rebrand the imported Android product code as ALVIS while preserving provenance."""
from pathlib import Path
import os
import re

ROOT = Path(__file__).resolve().parents[1]
EXCLUDED = {".git", ".github", "references", "licenses", "signing", ".gradle", "build"}
UPSTREAM_URL = "https://github.com/kinjal-devs/mika"
TOKEN = "__ALVIS_UPSTREAM_SOURCE_URL__"\nSIGNING_TOKEN = "__ALVIS_SIGNING_LINEAGE__"

def excluded(path: Path) -> bool:
    return any(part in EXCLUDED for part in path.relative_to(ROOT).parts)

def transform_text(value: str) -> str:
    value = value.replace(UPSTREAM_URL, TOKEN)\n    value = value.replace("signing/mika.lineage", SIGNING_TOKEN)
    value = value.replace("com.wangzan101.mika", "com.alvis.assistant")
    value = value.replace("com/wangzan101/mika", "com/alvis/assistant")
    value = value.replace("com\\\\wangzan101\\\\mika", "com\\\\alvis\\\\assistant")
    value = value.replace("MIKA", "ALVIS").replace("Mika", "ALVIS").replace("mika", "alvis")
    return value.replace(TOKEN, UPSTREAM_URL).replace(SIGNING_TOKEN, "signing/mika.lineage")

changed_files = 0
changed_strings = 0
for folder, dirs, files in os.walk(ROOT, topdown=True):
    current = Path(folder)
    dirs[:] = [d for d in dirs if d not in EXCLUDED and not (current / d).is_symlink()]
    if excluded(current):
        continue
    for filename in files:
        path = current / filename
        if path.is_symlink() or path.name == "rebrand-to-alvis.py" or path.suffix.lower() in {".png", ".jpg", ".jpeg", ".webp", ".gif", ".ico", ".aar", ".jar", ".so", ".dex", ".class", ".apk", ".xz", ".zip", ".pdf", ".ttf", ".otf"}:
            continue
        try:
            original = path.read_text(encoding="utf-8")
        except (UnicodeDecodeError, OSError):
            continue
        updated = transform_text(original)
        if updated != original:
            path.write_text(updated, encoding="utf-8", newline="")
            changed_files += 1
            changed_strings += 1

# Move package source directories to match the new namespace.
for old in sorted(ROOT.rglob("com/wangzan101/mika"), key=lambda p: len(p.parts), reverse=True):
    if excluded(old) or not old.exists():
        continue
    new = old.parent.parent / "alvis" / "assistant"
    new.parent.mkdir(parents=True, exist_ok=True)
    if new.exists():
        raise SystemExit(f"Refusing to merge package directory: {new}")
    old.rename(new)
    for parent in [old.parent, old.parent.parent]:
        try:
            parent.rmdir()
        except OSError:
            pass

# Rename product-named source files and directories, but never provenance/licence material.
for folder, dirs, files in os.walk(ROOT, topdown=False):
    current = Path(folder)
    if excluded(current):
        continue
    for name in files:
        if "mika" in name.lower():
            src = current / name
            dst = current / re.sub("mika", "alvis", name, flags=re.IGNORECASE)
            if src != dst and not dst.exists():
                src.rename(dst)
    for name in dirs:
        if "mika" in name.lower():
            src = current / name
            dst = current / re.sub("mika", "alvis", name, flags=re.IGNORECASE)
            if src.exists() and not dst.exists():
                src.rename(dst)

print(f"ALVIS rebrand changed {changed_files} text files.")
print("Preserved upstream source URL, third-party references, licence files, and signing lineage.")
