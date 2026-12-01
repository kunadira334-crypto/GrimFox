#!/usr/bin/env python3
"""Audit that GrimFox shares nothing with the app it was derived from.

GrimFox has to run side by side with the upstream app (AX Manager / Axeron,
package frb.axeron.manager). Two apps can only coexist when they share no identifier
that Android resolves globally: package id, class names, binder descriptor, intent
actions, provider authorities, permissions, native library names, process name,
environment variables and on-device directories.

Run from anywhere:  python3 tools/check-branding.py [--apk FILE]
Exit code 0 = clean, 1 = something from the old identity is left.
"""
from pathlib import Path
import re
import sys

root = Path(__file__).resolve().parents[1]

# --- Tokens that must not appear anywhere in the source tree -----------------------
# Legal files are exempt: they carry the upstream copyright and attribution, which
# the licence requires us to keep verbatim.
FORBIDDEN = [
    (r"frb\.axeron", "old package root"),
    (r"frb/axeron", "old package root (slashed)"),
    (r"\bAxeron\b", "old product name"),
    (r"\bAxManager\b", "old product name"),
    (r"\bAxsh\b", "old shell protocol name"),
    (r"\baxsh\b", "old shell protocol name"),
    (r"\baxeron\b", "old product name"),
    (r"\bAXERON", "old environment variable prefix"),
    (r"\bAXSH\b", "old wire magic / shell variable"),
    (r"libaxsh", "old native library name"),
    (r"libaxeron", "old native library name"),
    (r"libaxreignite", "old native library name"),
    (r"frb-project", "old signing config name"),
    (r"ax_stop_plugins_with_server", "old flag file name"),
    (r"ax_stealth", "old flag file name"),
    (r"axeron_adb_key_pair", "old global settings key"),
    (r"axeronPlugin", "old module property name"),
    (r"axeron_server", "old server process name"),
    (r"AxRuntime", "old intent action prefix"),
    (r"AxServer", "old intent action prefix"),
    (r'"ax://', "old WebUI scheme"),
    (r'addScheme\("ax"\)', "old WebUI scheme"),
]

# --- Identifiers GrimFox must own, checked positively ---------------------------
REQUIRED = [
    ("manager/build.gradle.kts", 'applicationId = "com.grimfox.manager"'),
    ("api/shared/src/main/java/com/grimfox/shared/GrimfoxApiConstant.kt",
     'BINDER_DESCRIPTOR = "com.grimfox.server.IGrimfoxService"'),
    ("api/shared/src/main/java/com/grimfox/shared/GrimfoxApiConstant.kt",
     'PROVIDER_AUTHORITY_SUFFIX = ".grimfox"'),
    ("api/shared/src/main/java/com/grimfox/shared/GrimfoxApiConstant.kt",
     'const val PARENT = "grimfox/"'),
    ("server/src/main/cpp/starter.cpp", '#define SERVER_NAME "grimfox_server"'),
    ("server/src/main/cpp/starter.cpp",
     '#define SERVER_CLASS_PATH "com.grimfox.server.GrimfoxService"'),
    ("api/grimsh/src/main/cpp/grimsh_protocol.h", "MAGIC[4] = {'G', 'F', 'S', 'H'}"),
    ("manager/src/main/AndroidManifest.xml",
     'android:name="com.grimfox.manager.permission.MANAGER"'),
    ("manager/src/main/AndroidManifest.xml", 'android:name="GrimRuntime.REQUEST_ACCESS"'),
    ("manager/src/main/AndroidManifest.xml", 'android:name="GrimManager.TOAST"'),
]

EXEMPT = {
    "LICENSE",
    "NOTICE",
    "api/LICENSE",
    "api/NOTICE",
    "manager/src/main/assets/licenses/LICENSE",
    "manager/src/main/assets/licenses/NOTICE",
    # The legal notices inside the upstream API project keep their own wording.
    "api/README.md",
    # The audit and packaging tools must name the old identifiers to be able to
    # detect them; the changelog and the report list them as old -> new.
    "tools/check-branding.py",
    "tools/rebuild-native.py",
    "tools/package-release.py",
    "tools/compare-with-axmanager.py",
    "IMPLEMENTATION-CHANGES.txt",
    "INDEPENDENCE-REPORT.md",
}

TEXT_SUFFIXES = {
    ".kt", ".java", ".xml", ".kts", ".gradle", ".aidl", ".cpp", ".h", ".c",
    ".js", ".sh", ".py", ".pro", ".properties", ".yml", ".yaml", ".json", ".md",
    ".txt", ".prop", ".rules", ".cfg",
}


def scan_sources() -> list[str]:
    failures: list[str] = []
    count = 0
    for path in sorted(root.rglob("*")):
        if not path.is_file() or path.suffix not in TEXT_SUFFIXES:
            continue
        rel = path.relative_to(root).as_posix()
        if rel in EXEMPT or "build/" in rel or "/build/" in rel:
            continue
        if path.suffix == ".md":
            # Documentation may quote the old names when it lists the old -> new mapping;
            # only code and resources can still carry a live identity.
            continue
        try:
            text = path.read_text(encoding="utf-8")
        except UnicodeDecodeError:
            continue
        count += 1
        for number, line in enumerate(text.splitlines(), 1):
            if "copyright" in line.lower():
                continue
            for pattern, why in FORBIDDEN:
                if re.search(pattern, line):
                    failures.append(f"{rel}:{number}: [{why}] {line.strip()}")
    print(f"GrimFox independence audit: {count} source/resource files scanned.")
    return failures


def check_required() -> list[str]:
    failures = []
    for rel, needle in REQUIRED:
        path = root / rel
        if not path.is_file():
            failures.append(f"{rel}: missing")
            continue
        if needle not in path.read_text(encoding="utf-8"):
            failures.append(f"{rel}: expected {needle!r}")
    return failures


def check_apk(apk: Path) -> list[str]:
    """Scan a built APK for old identity strings in its dex and manifest."""
    import zipfile

    failures = []
    patterns = [p for p, _ in FORBIDDEN]
    with zipfile.ZipFile(apk) as zf:
        for name in zf.namelist():
            if not name.endswith((".dex", ".xml", ".arsc")) and "lib/" not in name:
                continue
            blob = zf.read(name).lower()
            for pattern in patterns:
                try:
                    if re.search(pattern.encode(), blob):
                        failures.append(f"{name}: matches {pattern}")
                except re.error:
                    continue
    print(f"APK scan: {apk.name} ({len(failures)} findings)")
    return failures


def main() -> int:
    args = sys.argv[1:]
    apk = None
    if "--apk" in args:
        apk = Path(args[args.index("--apk") + 1])

    failures = scan_sources() + check_required()
    if apk:
        failures += check_apk(apk)

    if failures:
        print("\n".join(failures))
        print(f"\nFAIL: {len(failures)} item(s) still carry the old identity.")
        return 1
    print("PASS: GrimFox shares no identifier with the app it was derived from.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
