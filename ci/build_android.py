#!/usr/bin/env python3
"""Discover Android application modules, build Debug/Release APKs and verify output.

Environment (all optional):
  GITHUB_OUTPUT / GITHUB_STEP_SUMMARY  - written when running inside GitHub Actions
  SIGNING_MODE                         - 'mr-tk-ci' (default) or 'unsigned-release'
"""
from pathlib import Path
import os
import re
import shutil
import subprocess
import sys

ROOT = Path(__file__).resolve().parents[1]
SKIP_DIRS = {".gradle", "build", ".git", "node_modules"}
PLUGIN_PATTERNS = [
    re.compile(r"""id\s*\(?\s*["']com\.android\.application["']"""),
    re.compile(r"""apply\s+plugin\s*:\s*["']com\.android\.application["']"""),
    # version-catalog style: alias(libs.plugins.android.application)
    re.compile(r"""alias\s*\(\s*libs\.plugins\.[\w.]*android[\w.]*application[\w.]*\s*\)"""),
]
VERSION_NAME = re.compile(r"""versionName\s*=?\s*["']([^"']+)["']""")
VERSION_CODE = re.compile(r"""versionCode\s*=?\s*(\d+)""")


def find_modules():
    found = []
    candidates = list(ROOT.rglob("build.gradle")) + list(ROOT.rglob("build.gradle.kts"))
    for build_file in candidates:
        if any(part in SKIP_DIRS for part in build_file.relative_to(ROOT).parts[:-1]):
            continue
        try:
            content = build_file.read_text(encoding="utf-8")
        except (OSError, UnicodeError):
            continue
        applied = False
        for line in content.splitlines():
            if "apply false" in line or line.strip().startswith("//"):
                continue
            if any(pattern.search(line) for pattern in PLUGIN_PATTERNS):
                applied = True
                break
        if applied:
            rel = build_file.parent.relative_to(ROOT)
            gradle_path = ":" if str(rel) == "." else ":" + ":".join(rel.parts)
            found.append((gradle_path, build_file.parent, build_file))
    return sorted(set(found), key=lambda item: item[0])


def read_version(build_file):
    try:
        text = build_file.read_text(encoding="utf-8")
    except (OSError, UnicodeError):
        return "unknown", "0"
    name = VERSION_NAME.search(text)
    code = VERSION_CODE.search(text)
    return (name.group(1) if name else "unknown", code.group(1) if code else "0")


def safe(value):
    return re.sub(r"[^A-Za-z0-9._-]", "_", value)


def write_github_output(pairs):
    path = os.environ.get("GITHUB_OUTPUT")
    if not path:
        return
    with open(path, "a", encoding="utf-8") as fh:
        for key, value in pairs.items():
            fh.write(f"{key}={value}\n")


def write_summary(lines):
    path = os.environ.get("GITHUB_STEP_SUMMARY")
    if not path:
        return
    with open(path, "a", encoding="utf-8") as fh:
        fh.write("\n".join(lines) + "\n")


def gradle_command():
    wrapper = ROOT / "gradlew"
    wrapper_jar = ROOT / "gradle/wrapper/gradle-wrapper.jar"
    if wrapper.exists() and wrapper_jar.exists():
        return [str(wrapper)]
    gradle = shutil.which("gradle")
    if not gradle:
        return None
    return [gradle]


def main():
    modules = find_modules()
    if not modules:
        print("ERROR: No Android application modules were detected.", file=sys.stderr)
        print("The detector looks for com.android.application plugin declarations "
              "(id(...), apply plugin, or alias(libs.plugins.*.application)).", file=sys.stderr)
        return 2

    command = gradle_command()
    if command is None:
        print("ERROR: No complete Gradle Wrapper or installed Gradle executable.", file=sys.stderr)
        return 2

    signing_mode = os.environ.get("SIGNING_MODE", "mr-tk-ci")
    version_name, version_code = read_version(modules[0][2])
    write_github_output({
        "version_name": safe(version_name),
        "version_code": safe(version_code),
        "module_count": str(len(modules)),
    })

    print("Detected Android application modules:")
    for path, directory, _ in modules:
        print(f" - {path} ({directory.relative_to(ROOT)})")
    print(f"Version (first module): {version_name} ({version_code})")
    print(f"Signing mode: {signing_mode}")

    failures = []
    for module_path, _, _ in modules:
        for variant in ("Debug", "Release"):
            prefix = "" if module_path == ":" else module_path
            task = f"{prefix}:assemble{variant}"
            print(f"\n===== Running {task} =====", flush=True)
            result = subprocess.run(command + ["--no-daemon", "--stacktrace", task], cwd=ROOT)
            if result.returncode != 0:
                failures.append((task, result.returncode))
                print(f"FAILED: {task} (exit {result.returncode})", file=sys.stderr)
            else:
                print(f"SUCCESS: {task}", flush=True)

    if failures:
        print("\nBuild failures:", file=sys.stderr)
        for task, code in failures:
            print(f" - {task}: exit {code}", file=sys.stderr)
        return 1

    # Every module must have produced at least one Debug and one Release APK.
    missing = []
    for module_path, directory, _ in modules:
        for variant in ("debug", "release"):
            apks = [p for p in (directory / "build/outputs/apk").rglob("*.apk")
                    if variant in [part.lower() for part in p.relative_to(directory / "build/outputs/apk").parts]]
            if not apks:
                missing.append(f"{module_path} {variant}")
    apk_files = sorted(ROOT.glob("**/build/outputs/apk/**/*.apk"))
    if missing or not apk_files:
        print("ERROR: Gradle finished but expected APK output is missing: "
              + (", ".join(missing) or "no APK files at all"), file=sys.stderr)
        return 1

    print("\nGenerated APK files:")
    summary = ["## Generated APK files", "", f"Version: `{version_name}` (code `{version_code}`), signing mode: `{signing_mode}`", ""]
    for apk in apk_files:
        line = f"{apk.relative_to(ROOT)} ({apk.stat().st_size} bytes)"
        print(f" - {line}")
        summary.append(f"- `{line}`")
    write_summary(summary)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
