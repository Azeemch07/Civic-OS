plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "com.civicos.launcher"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.civicos.launcher"
        minSdk = 26
        // Head unit runs Android 13 (API 33); targeting 33 avoids newer-OS behaviour changes
        targetSdk = 33
        versionCode = 2
        versionName = "1.1"
    }
    buildTypes {
        release {
            isMinifyEnabled = false
            // Signed with the debug key so the release APK is directly installable
            signingConfig = signingConfigs.getByName("debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}
