# APKFUSION — Android APK Build Guide (বাংলা)

**APKS & XAPK CONVERTER** — Small Size. Big Power.

এটি Kotlin ও Jetpack Compose দিয়ে তৈরি Native Android project। মূল app source code, UI এবং বিদ্যমান feature রাখা হয়েছে।

## প্রজেক্টের Build Configuration

| বিষয় | শনাক্ত করা সেটিং |
|---|---|
| Android module | `:app` |
| Package / Application ID | `com.apk.fusion` |
| JDK | 17 |
| Gradle | 8.9 |
| Android Gradle Plugin | 8.7.2 |
| Kotlin | 2.1.20 |
| Compile SDK / Target SDK | 35 / 35 |
| Minimum SDK | 24 |
| Version | 1 (1.0) |

এই AGP সংস্করণের জন্য Gradle 8.9 এবং JDK 17 সামঞ্জস্যপূর্ণ।

## GitHub-এ APK Build করার নিয়ম

1. GitHub-এ একটি নতুন repository তৈরি করো।
2. এই ZIP extract করো।
3. Extract করা `APKFUSION` folder-এর **ভেতরের সব file ও folder** repository-র root-এ upload করো। শুধু বাইরের folder upload করে তার ভেতরে আরেকটি nested folder বানিও না।
4. সব file `main` অথবা `master` branch-এ commit করো।
5. GitHub repository-র **Actions** tab খোলো। Actions বন্ধ থাকলে Enable করো।
6. **Android APK Build** workflow নির্বাচন করে **Run workflow** চাপো। `main` বা `master`-এ push করলেও workflow নিজে থেকে চলবে।
7. Build শেষ হলে workflow run খুলে নিচের **Artifacts** section থেকে Debug অথবা Release artifact download করো।
8. Download করা artifact ZIP extract করলে APK পাবে।

Workflow project-এর Android application module খুঁজে Debug ও Release build চালানোর চেষ্টা করে। কোনো build task ব্যর্থ হলে workflow-ও failed দেখাবে। APK তৈরি না হলে success দেখাবে না।

## Signing System — Mr TK

Workflow হাতে চালালে (**Actions → Android APK Build → Run workflow → signing_mode**) দুটি mode পাবে। `main`/`master`-এ push করলে স্বয়ংক্রিয়ভাবে `mr-tk-ci` চলে।

| Mode | Debug APK | Release APK |
|---|---|---|
| `mr-tk-ci` (default) | অস্থায়ী CI key দিয়ে sign | অস্থায়ী CI key দিয়ে sign |
| `unsigned-release` | Gradle-এর standard debug key দিয়ে sign | **Unsigned** (`app-release-unsigned.apk`) — তোমার নিজের key দিয়ে sign করার জন্য |

- অস্থায়ী key প্রতিটি run-এ GitHub runner-এ তৈরি হয়: alias `mr-tk-auto-build`, certificate `CN=Mr TK`, V1 + V2 + V3 চালু।
- Password random, log-এ masked, repository-তে কখনো লেখা হয় না।
- `mr-tk-ci` mode-এ `apksigner verify` চলে; V1/V2/V3 না থাকলে build fail হয়।
- ZIP-এ বা artifact-এ কোনো keystore/password নেই।
- CI-signed APK তোমার স্থায়ী release identity নয়। এক key-র app অন্য key-র APK দিয়ে update হয় না — uninstall লাগতে পারে এবং app data মুছে যেতে পারে। প্রতিটি CI run নতুন key বানায়, তাই দুটি CI build একে অপরকে update করতে পারে না।
- `applicationId`, `namespace`, `versionCode`, `versionName` অপরিবর্তিত।

### নিজের personal key দিয়ে sign করা

1. `signing_mode = unsigned-release` দিয়ে workflow চালাও এবং **release-apks-UNSIGNED-for-personal-signing** artifact download করো।
2. নিজের কম্পিউটারে Android build-tools-এর `apksigner` দিয়ে sign করো (keystore গোপন রাখো):

```
zipalign -c -v 4 app-release-unsigned.apk
apksigner sign --ks my-release.jks --ks-key-alias my_alias \
  --v1-signing-enabled true --v2-signing-enabled true --v3-signing-enabled true \
  --out app-release-signed.apk app-release-unsigned.apk
apksigner verify -v --print-certs app-release-signed.apk
```

`zipalign -c` অসংগতি দেখালে আগে `zipalign -p -f 4 in.apk aligned.apk` চালিয়ে `aligned.apk` sign করো। Sign করার পর APK-এর ভেতরে কিছু বদলাবে না।

## XAPK / APKS সম্পর্কে

এই app archive থেকে APK file extract করে। কিন্তু `base.apk` এবং split APK-গুলোকে একটি universal single APK-তে merge করে না। Split package-এর আলাদা component একসঙ্গে install করার জন্য split-aware installer প্রয়োজন হতে পারে। বর্তমান functionality অক্ষত রাখা হয়েছে।

## Wrapper সংক্রান্ত গুরুত্বপূর্ণ নোট

Original ZIP-এ `gradle-wrapper.jar` ছিল না এবং offline পরিবেশে তৈরি করা যায়নি। তাই workflow `gradle-wrapper.properties`-এ লেখা Gradle (8.9) নিজে install করে build চালায়। প্রতিটি run-এ official wrapper file তৈরি করে **gradle-wrapper-files-to-commit** artifact হিসেবে দেওয়া হয় (ঐচ্ছিক; build fail করাতে পারে না)। চাইলে সেটি download করে `gradlew`, `gradlew.bat` ও `gradle/wrapper/*` repository-তে বসাতে পারো।

## সমস্যা হলে

- **Actions tab নেই:** repository root-এ project-এর file upload হয়েছে কি না এবং Actions enabled কি না দেখো।
- **Module detect হচ্ছে না:** detector `build.gradle` / `build.gradle.kts`-এ সরাসরি `com.android.application` plugin খোঁজে। শুধু version-catalog alias ব্যবহার করা অন্য project-এর জন্য detector আলাদাভাবে adjust করতে হবে।
- **SDK বা license error:** Actions log-এ Android SDK setup এবং Gradle task-এর error দেখো।
- **Dependency download error:** internet/repository availability পরীক্ষা করে workflow আবার চালাও।
- **Release signing error:** key-generation এবং Gradle signing log দেখো। Password log-এ প্রকাশ করবে না।
- **Build failed:** Actions log-এ যে task failed হয়েছে সেটি দেখো। Build fail হলে workflow success দাবি করবে না।

## GitHub-এ upload করার আগে Checklist

- [ ] ZIP extract করা হয়েছে।
- [ ] `APKFUSION` folder-এর ভেতরের contents repository root-এ upload করা হয়েছে।
- [ ] `main` বা `master` branch-এ commit করা হয়েছে।
- [ ] Actions enabled করা হয়েছে।
- [ ] `Android APK Build` workflow run করা হয়েছে।
- [ ] Build completed হলে Artifacts থেকে APK download করা হয়েছে।
