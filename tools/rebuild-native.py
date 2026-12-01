#!/usr/bin/env python3
"""Rebuild every native artefact GrimFox ships, from the maintained sources.

Four binaries are produced for four ABIs (16 files):

  libgrimfox.so        the starter executable (root/app_process launcher)      [executable]
  libgrimsh.so         the remote-shell client executable                       [executable]
  libgrimsh_host.so    JNI library behind the PTY host                         [JNI, RegisterNatives]
  libadb.so            JNI library behind ADB pairing                          [JNI, RegisterNatives]

The two JNI libraries register their natives by class name, so they have to be rebuilt
whenever the Kotlin package changes: a stale .so would look for the old class and the
natives would never bind.

Usage:
  python3 tools/rebuild-native.py --ndk /path/to/android-ndk-r29
  python3 tools/rebuild-native.py --ndk ... --boringssl-aar /path/boringssl.aar

Requirements: Python 3, NDK r29, network access for the BoringSSL AAR (once, cached).
"""
from __future__ import annotations

import argparse
import os
import subprocess
import sys
import urllib.request
import zipfile
from pathlib import Path

BORINGSSL_AAR_URL = (
    "https://repo1.maven.org/maven2/io/github/vvb2060/ndk/boringssl/20251124/"
    "boringssl-20251124.aar"
)

ABIS = {
    "arm64-v8a": "aarch64-linux-android26",
    "armeabi-v7a": "armv7a-linux-androideabi26",
    "x86": "i686-linux-android26",
    "x86_64": "x86_64-linux-android26",
}

COMMON_FLAGS = [
    "-std=c++17", "-Os", "-flto",
    "-Werror=format", "-fdata-sections", "-ffunction-sections",
    "-fno-exceptions", "-fno-rtti", "-fno-threadsafe-statics",
    "-fvisibility=hidden", "-fvisibility-inlines-hidden",
    "-static-libstdc++",
]

LINK_FLAGS = [
    "-Wl,--exclude-libs,ALL", "-Wl,--gc-sections", "-Wl,--strip-all",
    "-Wl,-z,max-page-size=16384",
]

#: Nothing from the previous identity may survive in a shipped binary.
FORBIDDEN = (b"axeron", b"axmanager", b"axsh", b"frb/")


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--ndk", default=os.environ.get("ANDROID_NDK_HOME"))
    parser.add_argument("--boringssl-aar", default=os.environ.get("BORINGSSL_AAR"))
    parser.add_argument("--cache", default=str(Path.home() / ".cache/grimfox-native"))
    args = parser.parse_args()

    if not args.ndk:
        parser.error("Supply --ndk or ANDROID_NDK_HOME (NDK r29)")
    root = Path(__file__).resolve().parents[1]
    ndk = Path(args.ndk).resolve()
    host = "darwin-x86_64" if sys.platform == "darwin" else "linux-x86_64"
    bin_dir = ndk / "toolchains/llvm/prebuilt" / host / "bin"
    if not bin_dir.exists():
        parser.error("NDK toolchain not found; this script supports Linux/macOS or WSL")

    cache = Path(args.cache)
    cache.mkdir(parents=True, exist_ok=True)
    bssl = fetch_boringssl(args.boringssl_aar, cache)

    server_cpp = root / "server/src/main/cpp"
    grimsh_cpp = root / "api/grimsh/src/main/cpp"
    adb_cpp = root / "adb/src/main/cpp"

    jobs = [
        ("libgrimfox.so",
         [server_cpp / n for n in ("starter.cpp", "misc.cpp", "selinux.cpp", "cgroup.cpp")],
         "exe"),
        ("libgrimsh.so",
         [grimsh_cpp / n for n in ("main.cpp", "transport.cpp", "daemon.cpp")],
         "exe"),
        ("libgrimsh_host.so",
         [grimsh_cpp / "host/pty_host.cpp", grimsh_cpp / "host/pts.cpp"],
         "jni"),
        ("libadb.so",
         [adb_cpp / "adb_pairing.cpp", adb_cpp / "misc.cpp"],
         "jni-adb"),
    ]

    for abi, triple in ABIS.items():
        out_dir = root / "manager/src/main/jniLibs" / abi
        out_dir.mkdir(parents=True, exist_ok=True)
        # stale binaries of the previous identity must not survive in the APK
        for stale in ("libaxeron.so", "libaxsh.so", "libaxsh_host.so", "libaxshboot.so"):
            (out_dir / stale).unlink(missing_ok=True)

        for name, sources, kind in jobs:
            out = out_dir / name
            flags = list(COMMON_FLAGS)
            link = list(LINK_FLAGS)
            extra_includes: list[str] = []
            libs: list[str] = []

            if kind == "exe":
                flags += ["-fPIE", "-pie"]
                libs += ["-llog", "-ldl", "-latomic"]
            elif kind == "jni":
                flags += ["-fPIC", "-shared"]
                libs += ["-llog", "-ldl"]
            elif kind == "jni-adb":
                flags += ["-fPIC", "-shared"]
                extra_includes += [
                    f"-I{bssl / 'prefab/modules/crypto_static/include'}",
                    f"-I{bssl / 'prefab/modules/ssl_static/include'}",
                ]
                libs += [
                    f"{bssl / f'prefab/modules/crypto_static/libs/android.{abi}/libcrypto_static.a'}",
                    f"{bssl / f'prefab/modules/ssl_static/libs/android.{abi}/libssl_static.a'}",
                    "-llog", "-ldl",
                ]

            cmd = [
                str(bin_dir / (triple + "-clang++")),
                *flags,
                *[f"-I{s.parent}" for s in sources],
                *extra_includes,
                *[str(s) for s in sources],
                *libs,
                *link,
                "-o", str(out),
            ]
            print(f"Building {abi}/{name}", flush=True)
            subprocess.run(cmd, check=True)
            subprocess.run(
                [str(bin_dir / "llvm-strip"), "--remove-section=.comment", str(out)], check=True
            )

            blob = out.read_bytes().lower()
            for forbidden in FORBIDDEN:
                if forbidden in blob:
                    raise SystemExit(
                        f"{name} still carries the old identity string {forbidden!r}; "
                        "the source it was built from was not fully renamed"
                    )
            print(f"  {name}: {out.stat().st_size} bytes", flush=True)

    print("All native artefacts rebuilt (4 binaries x 4 ABIs).", flush=True)
    return 0


def fetch_boringssl(aar_path: str | None, cache: Path) -> Path:
    """Unpack the BoringSSL prefab AAR into the cache and return its directory."""
    target = cache / "boringssl"
    if (target / "prefab/modules/crypto_static").is_dir():
        return target
    aar = Path(aar_path) if aar_path else cache / "boringssl.aar"
    if not aar.is_file():
        print(f"Downloading BoringSSL AAR to {aar}", flush=True)
        urllib.request.urlretrieve(BORINGSSL_AAR_URL, aar)
    with zipfile.ZipFile(aar) as zf:
        zf.extractall(target)
    if not (target / "prefab/modules/crypto_static").is_dir():
        raise SystemExit("BoringSSL AAR has no prefab modules")
    return target


if __name__ == "__main__":
    raise SystemExit(main())
