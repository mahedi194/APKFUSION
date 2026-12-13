#!/usr/bin/env python3
"""Discover Android application modules and build Debug/Release APKs."""
from pathlib import Path
import re
import shutil
import subprocess
import sys

ROOT = Path(__file__).resolve().parents[1]
PLUGIN_PATTERNS = [
    re.compile(r"""id\s*\(?\s*["']com\.android\.application["']"""),
    re.compile(r"""apply\s+plugin\s*:\s*["']com\.android\.application["']"""),
]

def find_modules():
    found = []
    candidates = list(ROOT.rglob("build.gradle")) + list(ROOT.rglob("build.gradle.kts"))
    for build_file in candidates:
        if any(part in {".gradle", "build", ".git"} for part in build_file.parts):
            continue
        try:
            content = build_file.read_text(encoding="utf-8")
        except (OSError, UnicodeError):
            continue
        applied = False
        for line in content.splitlines():
            if "apply false" in line:
                continue
            if any(pattern.search(line) for pattern in PLUGIN_PATTERNS):
                applied = True
                break
        if applied:
            rel = build_file.parent.relative_to(ROOT)
            gradle_path = ":" if str(rel) == "." else ":" + ":".join(rel.parts)
            found.append((gradle_path, build_file.parent))
    return sorted(set(found), key=lambda item: item[0])

def main():
    modules = find_modules()
    if not modules:
        print("ERROR: No Android application modules were detected.", file=sys.stderr)
        print("The detector supports explicit com.android.application plugin declarations.", file=sys.stderr)
        return 2

    wrapper = ROOT / "gradlew"
    wrapper_jar = ROOT / "gradle/wrapper/gradle-wrapper.jar"
    if wrapper.exists() and wrapper_jar.exists():
        command = [str(wrapper)]
    else:
        gradle = shutil.which("gradle")
        if not gradle:
            print("ERROR: No complete Gradle Wrapper or installed Gradle executable.", file=sys.stderr)
            return 2
        command = [gradle]

    print("Detected Android application modules:")
    for path, directory in modules:
        print(f" - {path} ({directory.relative_to(ROOT)})")

    failures = []
    for module_path, _ in modules:
        for variant in ("Debug", "Release"):
            task = f"{module_path}:assemble{variant}" if module_path != ":" else ":assemble{variant}"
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

    apk_files = list(ROOT.glob("**/build/outputs/apk/**/*.apk"))
    if not apk_files:
        print("ERROR: Gradle tasks completed but no APK files were found.", file=sys.stderr)
        return 1
    print("\nGenerated APK files:")
    for apk in apk_files:
        print(f" - {apk.relative_to(ROOT)} ({apk.stat().st_size} bytes)")
    return 0

if __name__ == "__main__":
    raise SystemExit(main())
