plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.itamapoke.wear"
    compileSdk = 34
    ndkVersion = "27.1.12297006"

    defaultConfig {
        applicationId = "com.itamapoke.wear"
        minSdk = 30
        targetSdk = 34
        versionCode = 1
        versionName = "0.1.0"
        // Galaxy Watch runs a 32-bit userland (armeabi-v7a) even on 64-bit
        // cores; arm64 is for watches and emulators that do not.
        ndk { abiFilters += listOf("armeabi-v7a", "arm64-v8a") }
    }

    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }

    // The same fixed, throwaway debug key as the web shell, so every build
    // (local or CI) installs over the previous one.
    signingConfigs {
        getByName("debug") {
            storeFile = file("../../browser_ver/native/android/app/debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    // What goes on the watch: a debug build runs uncompiled and Compose is far
    // slower in it. Same key, so it installs over the debug one.
    buildTypes {
        release { signingConfig = signingConfigs.getByName("debug") }
    }

    buildFeatures { compose = true }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.06.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.activity:activity-compose:1.9.0")
    // Only a transitive dependency, but older than 1.3 fails the release lint.
    implementation("androidx.fragment:fragment:1.6.2")
    implementation("androidx.wear:wear-input:1.2.0")
    implementation("androidx.wear:wear:1.3.0")  // always-on
    // 2.10 needs compileSdk 35.
    implementation("androidx.work:work-runtime-ktx:2.9.1")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")  // android.jar only has stubs
}
