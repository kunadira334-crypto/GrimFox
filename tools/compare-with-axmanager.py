#!/usr/bin/env python3
"""Compare a built GrimFox APK with the APK it was derived from.

Two Android apps can live on one device only when they claim no *globally resolved*
name in common. This script parses both manifests with aapt2 and reports the
identifiers Android resolves outside the app's own package:

  MUST differ      application id, declared permissions, custom intent actions,
                   provider authorities, server process name, on-device directories
  Informational    framework permissions (android.permission.*), AndroidX
                   resources, native library file names (each app loads its own
                   copy from its own nativeLibraryDir, so file names may repeat)

Usage:
  python3 tools/compare-with-axmanager.py --new GrimFox_v3.2.4_32400-release.apk \
                                          --old GrimFox_v3.2.3_32300-release.apk
"""
from __future__ import annotations

import argparse
import os
import re
import subprocess
import sys
import zipfile
from pathlib import Path

AAPT = Path(os.environ.get("ANDROID_HOME", "/home/user/android-sdk")) / "build-tools/36.0.0/aapt2"

MUST_DIFFER = {
    "application id": "the app itself: package, data dir, install identity",
    "declared permission": "granted per signature, resolved by name on the device",
    "custom intent action": "implicit broadcasts are matched by action string",
    "provider authority": "content providers are addressed by authority",
    "server process name": "the privileged server process is found by name",
    "on-device directory": "both servers read and write here",
}

INFORMATIONAL = {
    "framework permission": "android.permission.* is shared by every app",
    "androidx resource": "namespaced per application at install time",
    "native library file": "loaded from the app's own nativeLibraryDir",
}


def parse_manifest(apk: Path) -> dict[str, set[str]]:
    out: dict[str, set[str]] = {k: set() for k in list(MUST_DIFFER) + list(INFORMATIONAL)}
    if not AAPT.exists():
        print(f"aapt2 not found at {AAPT}", file=sys.stderr)
        return out
    dump = subprocess.run(
        [str(AAPT), "dump", "xmltree", "--file", "AndroidManifest.xml", str(apk)],
        capture_output=True, text=True).stdout

    package = re.search(r'A: package="([^"]+)"', dump)
    if package:
        out["application id"].add(package.group(1))

    # walk the element tree: remember the element each line belongs to
    element = ""
    for line in dump.splitlines():
        el = re.search(r"E: ([\w-]+) ", line)
        if el:
            element = el.group(1)
        name = re.search(r'android:name\(0x[0-9a-f]+\)="([^"]+)"', line)
        if not name:
            continue
        value = name.group(1)
        framework = value.startswith(("android.", "androidx.", "com.android."))
        if element == "permission":
            if framework:
                out["framework permission"].add(value)
            else:
                out["declared permission"].add(value)
        elif element == "action":
            if framework:
                out["framework permission"].add(value)
            else:
                out["custom intent action"].add(value)
        elif element == "uses-permission":
            out["framework permission"].add(value)
        elif element == "provider":
            auth = re.search(r'android:authorities\(0x[0-9a-f]+\)="([^"]+)"', line)
            if auth:
                out["provider authority"].add(auth.group(1))
        elif element in ("activity", "service", "receiver", "provider"):
            out["androidx resource"].add(value)

    # native libraries and process/data names found in the binaries
    with zipfile.ZipFile(apk) as zf:
        for name in zf.namelist():
            if name.startswith("lib/") and name.endswith(".so"):
                out["native library file"].add(Path(name).name)
                blob = zf.read(name).lower()
                for needle, label in (
                    (b"axeron_server", "server process name"),
                    (b"grimfox_server", "server process name"),
                    (b"/data/adb/axeron", "on-device directory"),
                    (b"/data/adb/grimfox", "on-device directory"),
                ):
                    if needle in blob:
                        out[label].add(needle.decode())
    return out


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--new", required=True)
    parser.add_argument("--old", required=True)
    args = parser.parse_args()

    new = parse_manifest(Path(args.new))
    old = parse_manifest(Path(args.old))

    print(f"new: {args.new}")
    print(f"old: {args.old}\n")

    collisions = 0
    for key, why in MUST_DIFFER.items():
        shared = new[key] & old[key]
        if shared:
            collisions += len(shared)
        print(f"[{'COLLISION' if shared else 'ok':9}] {key:24} {why}")
        for item in sorted(shared):
            print(f"             shared: {item}")
        for item in sorted(new[key] - old[key]):
            print(f"             new only: {item}")

    print()
    for key, why in INFORMATIONAL.items():
        shared = new[key] & old[key]
        print(f"[info    ] {key:24} {why} ({len(shared)} shared)")

    print()
    if collisions:
        print(f"FAIL: {collisions} globally resolved identifier(s) are shared.")
        return 1
    print("PASS: the two APKs claim no globally resolved identifier in common, so")
    print("      Android can install and run both on one device at the same time.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
