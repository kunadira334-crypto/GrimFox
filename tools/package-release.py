#!/usr/bin/env python3
"""Collect the release evidence for an independent GrimFox build.

Writes release-metadata/ (manifest dump, APK verification, native verification,
build checks) and QA-RESULTS.json, and prints the independence audit result.

Usage:
  python3 tools/package-release.py --apk manager/build/outputs/apk/release/<file>.apk \
      [--debug-apk ...] [--reference-apk <old apk>] [--sdk /path/to/android-sdk]
"""
from __future__ import annotations

import argparse
import hashlib
import json
import os
import re
import shutil
import subprocess
import sys
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]

#: Tokens that must not appear anywhere in the shipped APK.
FORBIDDEN = [
    "frb.axeron", "frb/axeron", "Axeron", "AxManager", "Axsh", "axsh", "axeron",
    "AXERON", "AXSH", "libaxsh", "libaxeron", "libaxreignite",
    "ax_stop_plugins_with_server", "ax_stealth", "axeronPlugin", "axeron_server",
    "AxRuntime", "AxServer", "ax://",
]

#: Legally required attributions that stay in the APK on purpose.
LEGAL_IN_APK = ["LICENSE", "NOTICE", "FONT_LICENSE_OFL.txt", "FONT_LICENSE_JETBRAINS_MONO.txt"]


def sha256(path: Path) -> str:
    h = hashlib.sha256()
    with path.open("rb") as fh:
        for chunk in iter(lambda: fh.read(1 << 20), b""):
            h.update(chunk)
    return h.hexdigest()


def audit_apk(apk: Path) -> list[str]:
    """Every string the APK still carries that belongs to the old identity."""
    findings: list[str] = []
    with zipfile.ZipFile(apk) as zf:
        for name in zf.namelist():
            if name.startswith("assets/licenses/") or name in ("LICENSE", "NOTICE"):
                continue
            blob = zf.read(name)
            try:
                text = blob.decode("utf-8", errors="ignore")
            except Exception:
                text = ""
            for token in FORBIDDEN:
                if token in text:
                    findings.append(f"{name}: {token}")
            # binary dex strings are stored as UTF-8 in the string pool, but check raw bytes too
            for token in (b"frb/axeron", b"frb.axeron", b"axeron_server", b"libaxsh"):
                if token in blob.lower():
                    findings.append(f"{name}: {token.decode()} (raw)")
    return findings


def elf_info(path: Path, readelf: Path | None) -> dict:
    info = {"file": str(path.relative_to(ROOT)), "sha256": sha256(path), "bytes": path.stat().st_size}
    blob = path.read_bytes()
    info["format"] = "ELF" if blob[:4] == b"\x7fELF" else "unknown"
    if readelf:
        out = subprocess.run([str(readelf), "-h", "-d", str(path)],
                             capture_output=True, text=True).stdout
        machine = re.search(r"Machine:\s+(.+)", out)
        deps = re.findall(r"Shared library: \[(.+?)\]", out)
        if machine:
            info["machine"] = machine.group(1).strip()
        if deps:
            info["dependencies"] = deps
    return info


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--apk", required=True)
    parser.add_argument("--debug-apk")
    parser.add_argument("--reference-apk")
    parser.add_argument("--sdk", default=os.environ.get("ANDROID_HOME", "/home/user/android-sdk"))
    args = parser.parse_args()


    apk = Path(args.apk).resolve()
    aapt = Path(args.sdk) / "build-tools/36.0.0/aapt2"
    readelf = Path(args.sdk) / "ndk/29.0.14206865/toolchains/llvm/prebuilt/linux-x86_64/bin/llvm-readelf"
    if not readelf.exists():
        readelf = None

    meta_dir = ROOT / "release-metadata"
    meta_dir.mkdir(exist_ok=True)

    # --- manifest dump ------------------------------------------------------------
    if aapt.exists():
        dump = subprocess.run([str(aapt), "dump", "xmltree", "--file", "AndroidManifest.xml", str(apk)],
                              capture_output=True, text=True).stdout
        (meta_dir / "manifest.txt").write_text(dump, encoding="utf-8")

    # --- signature ---------------------------------------------------------------
    apksigner = Path(args.sdk) / "build-tools/36.0.0/apksigner"
    if apksigner.exists():
        out = subprocess.run([str(apksigner), "verify", "--verbose", "--print-certs", str(apk)],
                             capture_output=True, text=True)
        (meta_dir / "signature.txt").write_text(
            (out.stdout + out.stderr).strip() + "\n", encoding="utf-8")

    # --- identity audit -----------------------------------------------------------
    findings = audit_apk(apk)

    # --- native files -------------------------------------------------------------
    native_files = []
    with zipfile.ZipFile(apk) as zf:
        for name in sorted(zf.namelist()):
            if name.startswith("lib/") and name.endswith(".so"):
                native_files.append(name)

    native_dir = ROOT / "manager/src/main/jniLibs"
    native_verification = []
    for path in sorted(native_dir.rglob("*.so")):
        native_verification.append(elf_info(path, readelf))
    (meta_dir / "native-verification.json").write_text(
        json.dumps(native_verification, indent=2), encoding="utf-8")

    # --- APK verification ---------------------------------------------------------
    badging = ""
    if aapt.exists():
        badging = subprocess.run([str(aapt), "dump", "badging", str(apk)],
                                 capture_output=True, text=True).stdout
    pkg = re.search(r"package: name='([^']+)'", badging)
    vcode = re.search(r"versionCode='(\d+)'", badging)
    vname = re.search(r"versionName='([^']+)'", badging)
    debuggable = re.search(r"application-debuggable: '(\w+)'", badging)

    with zipfile.ZipFile(apk) as zf:
        legal_present = [f for f in LEGAL_IN_APK if f"assets/licenses/{f}" in zf.namelist()
                         or f in zf.namelist()]

    apk_verification = {
        "apkSha256": sha256(apk),
        "apkBytes": apk.stat().st_size,
        "applicationId": pkg.group(1) if pkg else None,
        "versionName": vname.group(1) if vname else None,
        "versionCode": int(vcode.group(1)) if vcode else None,
        "debuggable": debuggable.group(1) == "true" if debuggable else None,
        "legalFilesInApk": legal_present,
        "nativeDirectoryFiles": native_files,
        "oldIdentityStringsFound": findings,
        "independent": not findings,
    }
    (meta_dir / "apk-verification.json").write_text(
        json.dumps(apk_verification, indent=2), encoding="utf-8")

    # --- build checks -------------------------------------------------------------
    checks = [
        f"APK: {apk.name}",
        f"applicationId: {apk_verification['applicationId']}",
        f"version: {apk_verification['versionName']} ({apk_verification['versionCode']})",
        f"old-identity strings in APK: {len(findings)}",
        f"native libraries in APK: {len(native_files)}",
    ]
    (meta_dir / "build-checks.txt").write_text("\n".join(checks) + "\n", encoding="utf-8")

    # --- QA summary ---------------------------------------------------------------
    qa = {
        "project": "GrimFox — Soft Glow (independent build)",
        "version_name": apk_verification["versionName"],
        "version_code": apk_verification["versionCode"],
        "application_id": apk_verification["applicationId"],
        "apk": {
            "file": apk.name,
            "bytes": apk_verification["apkBytes"],
            "sha256": apk_verification["apkSha256"],
            "build_type": "release" if "release" in apk.name else "debug",
            "debuggable": apk_verification["debuggable"],
        },
        "independence": {
            "audit_findings": findings,
            "clean": not findings,
            "reference_apk": args.reference_apk,
        },
    }
    tests = ROOT / "manager/build/test-results/testDebugUnitTest"
    if tests.is_dir():
        total = failures = errors = skipped = 0
        for xml in tests.glob("*.xml"):
            head = xml.read_text(encoding="utf-8", errors="ignore")[:2000]
            m = None
            attrs = {}
            for key in ("tests", "failures", "errors", "skipped"):
                km = re.search(key + r'="(\d+)"', head)
                if km:
                    attrs[key] = int(km.group(1))
            m = attrs if len(attrs) == 4 else None
            if m:
                total += m["tests"]; failures += m["failures"]
                errors += m["errors"]; skipped += m["skipped"]
        qa["tests"] = {"tests": total, "failures": failures, "errors": errors, "skipped": skipped}
    (ROOT / "QA-RESULTS.json").write_text(json.dumps(qa, indent=2), encoding="utf-8")

    print(json.dumps(qa, indent=2))
    if findings:
        print("\nFAIL: the APK still carries old identity strings:")
        for f in findings:
            print("  " + f)
        return 1
    print("\nPASS: the APK carries no identifier of the app it was derived from.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
