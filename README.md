# APKFUSION

**APKS & XAPK CONVERTER** — Small Size. Big Power.

Native Android application built with Kotlin and Jetpack Compose.

## Project build profile

| Component | Configuration |
|---|---|
| Android application module | `:app` |
| Namespace / application ID | `com.apk.fusion` |
| JDK | 17 |
| Gradle | 8.9 |
| Android Gradle Plugin | 8.7.2 |
| Kotlin | 2.1.20 |
| Compile / target SDK | 35 / 35 |
| Minimum SDK | 24 |
| Version | 1 (1.0) |

AGP 8.7.2 requires Gradle 8.9 and JDK 17. The checked-in versions are aligned.

## Features currently present

- Opens ZIP-compatible `.xapk` and `.apks` archives through Android's Storage Access Framework.
- Scans archive entries and lists `.apk` files.
- Extracts APK entries to a folder chosen by the user.
- Rejects absolute paths and `..` path segments; output filenames are sanitized and collisions receive suffixes.
- Uses streaming ZIP processing and background coroutines.
- Shows an in-memory operation history for the current app session.

**Important:** extracting APK files is not the same as merging split APKs into one universal APK. An archive containing `base.apk` and configuration/feature splits still contains separate package components. This project preserves that behavior and does not claim to merge them.

## Build APKs with GitHub Actions

1. Create a new repository on GitHub.
2. Extract this ZIP on your phone.
3. Open the `APKFUSION` folder and upload **the contents inside it** to the repository root. Do not upload only the outer folder as a nested directory.
4. Commit the files to the `main` or `master` branch.
5. Open the repository's **Actions** tab. Enable Actions if GitHub asks.
6. Select **Android APK Build** and choose **Run workflow**, or push another commit to `main`/`master`.
7. Open the completed workflow run. Download the Debug and/or Release artifact from the **Artifacts** section.
8. Extract the downloaded artifact ZIP to get the `.apk` file.

The workflow detects application modules with explicit `com.android.application` plugin declarations, then attempts both `assembleDebug` and `assembleRelease` for each detected module. It uploads any APK files produced, and the job fails if a requested build task fails or no APK is generated.

## Signing

- Debug APKs use Android Gradle's standard debug signing key.
- GitHub Actions creates a temporary keystore for the Release build. Its alias is `mr-tk-auto-build` and its certificate common name is `Mr TK`.
- V1, V2 and V3 APK signature schemes are enabled in the CI signing configuration where supported by the configured AGP.
- The temporary keystore is generated on the GitHub runner. It is not included in this ZIP, committed to the repository, or retained as a downloadable artifact.
- The CI-signed Release APK is for testing/distribution experiments, **not** a permanent personal release identity.
- Android updates generally require the new APK to be signed by the same signing identity as the installed app. An APK signed with this temporary CI key cannot be updated in place by an APK signed with a different personal key; users may need to uninstall first, which can remove app data.
- For a long-term public release, configure your own protected signing key in a later release workflow. Never commit that key or its passwords.

For a local unsigned Release APK, run `assembleRelease` without the `CI_KEYSTORE_PATH`, `CI_STORE_PASSWORD`, `CI_KEY_ALIAS` and `CI_KEY_PASSWORD` environment variables. Whether the resulting artifact is unsigned depends on the AGP/build-type configuration. The GitHub workflow intentionally supplies a temporary key so its Release APK is signed.

## Gradle Wrapper note

The supplied archive did not contain `gradle-wrapper.jar`; its `gradlew` scripts were lightweight launchers that call an already-installed Gradle. A genuine wrapper JAR could not be safely generated in this offline repair environment. To avoid a broken wrapper download, GitHub Actions installs the pinned Gradle 8.9 distribution directly and invokes it. The workflow does not depend on a local wrapper JAR.

## Troubleshooting

- **Actions does not appear:** make sure the project files are at the repository root and Actions are enabled.
- **No application module detected:** the detector currently looks for explicit `com.android.application` plugin declarations in `build.gradle` or `build.gradle.kts`. Projects using only version-catalog plugin aliases need a project-specific detector adjustment.
- **SDK/license error:** check the Actions log around Android SDK setup and Gradle SDK installation.
- **Dependency resolution error:** retry after checking the repository's dependency availability and the Gradle log.
- **Release signing error:** inspect the key-generation and Gradle signing log. Do not print or commit signing passwords.
- **Build failure:** open the failed task in the Actions log. The workflow deliberately reports a failure rather than claiming success without APK output.

## Project structure

- `app/` — Android application source and resources
- `ci/build_android.py` — application-module discovery and Debug/Release build runner
- `.github/workflows/android-build.yml` — GitHub Actions workflow
- `gradle/` — Gradle wrapper properties (wrapper JAR is not present in this supplied archive)
- `README_BN.md` — Bengali guide
