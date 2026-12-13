plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}
val ciKeystorePath = System.getenv("CI_KEYSTORE_PATH")
val ciStorePassword = System.getenv("CI_STORE_PASSWORD")
val ciKeyAlias = System.getenv("CI_KEY_ALIAS")
val ciKeyPassword = System.getenv("CI_KEY_PASSWORD")
val hasCiSigning = listOf(ciKeystorePath, ciStorePassword, ciKeyAlias, ciKeyPassword).all { !it.isNullOrBlank() }

android {
    namespace = "com.apk.fusion"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.apk.fusion"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }
    signingConfigs {
        if (hasCiSigning) {
            create("ci") {
                storeFile = file(ciKeystorePath!!)
                storePassword = ciStorePassword!!
                keyAlias = ciKeyAlias!!
                keyPassword = ciKeyPassword!!
                enableV1Signing = true
                enableV2Signing = true
                enableV3Signing = true
            }
        }
    }
    buildTypes {
        getByName("debug") {
            // Only in CI: sign Debug with the same temporary "Mr TK" key (V1/V2/V3).
            // Locally (no CI_* variables) AGP's standard debug key is used.
            if (hasCiSigning) {
                signingConfig = signingConfigs.getByName("ci")
            }
        }
        getByName("release") {
            if (hasCiSigning) {
                signingConfig = signingConfigs.getByName("ci")
            }
            isMinifyEnabled = false
        }
    }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}
dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
