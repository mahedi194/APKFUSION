# APKFUSION — Repair Audit (second pass)

## Project profile (unchanged)
Kotlin / Jetpack Compose, single module `:app`, `com.apk.fusion`, versionCode 1 / versionName 1.0, minSdk 24, compile/target 35.
Toolchain: JDK 17, Gradle 8.9, AGP 8.7.2, Kotlin 2.1.20 — mutually compatible (AGP 8.7 needs Gradle >= 8.9 and JDK 17).

## Problems found in the supplied package
1. `ci/build_android.py`: the root-module task string lacked an `f` prefix (would run `:assemble{variant}`); success only required *any* APK; version was not read.
2. Debug APKs were not signed with the Mr TK CI key (inconsistent with the V1/V2/V3 requirement).
3. No way to obtain an UNSIGNED Release APK for personal signing in CI.
4. Artifact names hard-coded `v1.0`; Gradle version hard-coded in the workflow.
5. `cache: gradle` in setup-java duplicated setup-gradle caching.
6. No automated signature verification; no official wrapper available to the user.
7. `gradlew`/`gradlew.bat` are launchers, not the official wrapper (no JAR). Could not be fixed offline.

## Changes
- Modified: `.github/workflows/android-build.yml`, `ci/build_android.py`, `app/build.gradle.kts` (Debug uses CI key when CI_* vars exist; otherwise unchanged), `README.md`, `README_BN.md`.
- No application source, resource, manifest, dependency or version change.

## Validation performed here
- Workflow YAML parsed; helper compiled; all XML parsed.
- Helper run with a stub `gradle`: module `:app` and version 1.0 (1) detected; helper correctly FAILED because no APKs existed.
- Keystore command (alias `mr-tk-auto-build`, `CN=Mr TK`) executed successfully with JDK 21.
- Secret scan: no keys/passwords in the project.

## NOT tested
No Android SDK/Gradle/network here: Gradle build, APK output, apksigner verification and the GitHub Actions run were NOT executed. The Kotlin source was reviewed by reading only, not compiled.


## Signature-verification workflow repair (2026-12-14)
- Pin verification to Android Build Tools 34.0.0, which this workflow explicitly installs, rather than selecting an arbitrary newest preinstalled build-tools directory.
- Use the documented `apksigner verify --verbose --print-certs --min-sdk-version 24` verification invocation.
- Remove the brittle manual V1/V2/V3 output-text grep; successful `apksigner verify` is the authoritative signature validity check.
- Print full verifier diagnostics and fail clearly if an APK is absent or verification fails.
- Correctly skip only Release APK verification in the explicitly selected `unsigned-release` mode; Debug APKs remain verified.
- Note: this environment cannot run GitHub Actions or Android SDK signing end-to-end. The workflow repair is statically validated; the next GitHub Actions run is required to confirm the result.
