plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.itamapoke.web"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.itamapoke.web"
        minSdk = 26   // WASM streaming compile + WebViewAssetLoader need a modern WebView
        targetSdk = 34
        versionCode = 1
        versionName = "0.9.0"
    }

    // A fixed debug key. The SDK's default debug key is generated per
    // machine, so every CI run signed with a different one and `adb install -r`
    // refused to update over the previous build (the pushed mons and app data
    // were lost on each uninstall). Debug-only, throwaway: this signs a
    // personal sideload, not a store release.
    signingConfigs {
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("androidx.activity:activity-ktx:1.9.0")
    // WebViewAssetLoader: serves the bundled web/ folder from a real https
    // origin so IndexedDB and the service worker behave (see MainActivity).
    implementation("androidx.webkit:webkit:1.11.0")
}
