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

- Debug APK Android-এর standard debug key দিয়ে sign হয়।
- GitHub Actions প্রতিটি run-এ অস্থায়ী Release keystore তৈরি করে।
- Alias: `mr-tk-auto-build`
- Certificate identity: `CN=Mr TK`
- V1, V2 ও V3 signing scheme CI configuration-এ enable করা আছে, ব্যবহৃত AGP যতটুকু support করে।
- Keystore এই ZIP-এ নেই এবং GitHub repository-তে commit হয় না।
- CI Release APK-এর signature অস্থায়ী। এটি তোমার স্থায়ী personal release key নয়।

**খুব গুরুত্বপূর্ণ:** এক key দিয়ে install করা app-কে অন্য key দিয়ে sign করা APK দিয়ে সাধারণত সরাসরি update করা যায় না। Temporary CI key দিয়ে install করা APK পরে personal key দিয়ে update করতে গেলে uninstall প্রয়োজন হতে পারে; এতে app data মুছে যেতে পারে। স্থায়ী release-এর আগে নিজের personal release key ব্যবহার করতে হবে। কখনো keystore বা password public repository-তে upload করবে না।

## XAPK / APKS সম্পর্কে

এই app archive থেকে APK file extract করে। কিন্তু `base.apk` এবং split APK-গুলোকে একটি universal single APK-তে merge করে না। Split package-এর আলাদা component একসঙ্গে install করার জন্য split-aware installer প্রয়োজন হতে পারে। বর্তমান functionality অক্ষত রাখা হয়েছে।

## Wrapper সংক্রান্ত গুরুত্বপূর্ণ নোট

Original ZIP-এ `gradle-wrapper.jar` ছিল না; `gradlew` script শুধু আগে থেকে install থাকা Gradle চালায়। এই repair environment-এ internet access না থাকায় genuine wrapper JAR নিরাপদভাবে তৈরি করা সম্ভব হয়নি। তাই GitHub Actions নিজেই Gradle 8.9 install করে build চালায়। GitHub build-এর জন্য local wrapper JAR প্রয়োজন হয় না।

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
