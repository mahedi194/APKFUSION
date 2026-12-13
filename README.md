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

The workflow detects application modules with explicit `com.android.application` plugin declarations, then attempts both `assembleDebug` and `assembleRelease` for each detected module. It reads the version from the module, uploads Debug and Release APKs with the version in the artifact name, and the job fails if a build task fails or a Debug/Release APK is missing.

## Signing

Two modes are available when you run the workflow manually (**Actions → Android APK Build → Run workflow → signing_mode**). Pushes to `main`/`master` use the default `mr-tk-ci`.

| Mode | Debug APK | Release APK |
|---|---|---|
| `mr-tk-ci` (default) | Signed with the temporary CI key | Signed with the temporary CI key |
| `unsigned-release` | Signed with AGP's standard debug key (always signed by Gradle) | **Unsigned** (`app-release-unsigned.apk`) for your own personal signing |

- The temporary key is generated on the GitHub runner on every run: alias `mr-tk-auto-build`, certificate `CN=Mr TK`, V1 + V2 + V3 schemes enabled. The password is random, masked in logs, and never written to the repository.
- The workflow runs `apksigner verify` on every signed APK and fails if V1, V2 or V3 is missing in `mr-tk-ci` mode.
- No keystore or password is in this ZIP, and none is uploaded as an artifact.
- A CI-signed APK is **not** your permanent release identity. Android only updates an installed app with an APK signed by the same key, so an app installed from a temporary-key APK cannot be updated by one signed with your personal key (uninstall first; this can erase app data). Every CI run creates a *new* temporary key, so two CI builds also cannot update each other.
- `applicationId`, `namespace`, `versionCode` and `versionName` are untouched.

### Signing with your own personal key

1. Run the workflow with `signing_mode = unsigned-release` and download the **release-apks-UNSIGNED-for-personal-signing** artifact.
2. Check alignment, then sign with `apksigner` from Android build-tools (do this on your own machine; keep your keystore private):

```
zipalign -c -v 4 app-release-unsigned.apk
apksigner sign --ks my-release.jks --ks-key-alias my_alias \
  --v1-signing-enabled true --v2-signing-enabled true --v3-signing-enabled true \
  --out app-release-signed.apk app-release-unsigned.apk
apksigner verify -v --print-certs app-release-signed.apk
```

If `zipalign -c` reports misalignment, run `zipalign -p -f 4 in.apk aligned.apk` first and sign `aligned.apk`. Never edit APK contents after signing.

## Gradle Wrapper note

The supplied archive had no `gradle-wrapper.jar`, and one could not be generated offline. The workflow therefore installs the Gradle version named in `gradle/wrapper/gradle-wrapper.properties` (8.9) directly. As a convenience, every run also generates official wrapper files and uploads them as the **gradle-wrapper-files-to-commit** artifact (this step is optional and cannot fail the build). To get a full wrapper, download that artifact and copy `gradlew`, `gradlew.bat` and `gradle/wrapper/*` into your repository, replacing the lightweight launchers. The build helper uses the wrapper automatically when the JAR exists.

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
