plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "dev.home.samsungtv"
    compileSdk = 36
    defaultConfig {
        applicationId = "dev.home.samsungtv"
        minSdk = 30
        targetSdk = 30 // the stick runs Android 11; this app is only side-loaded there
        versionCode = 1
        versionName = "1.0"
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs["debug"] // side-loaded on one TV stick, never published
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    lint { checkReleaseBuilds = false }
    androidResources { noCompress += "ttf" } // mapped straight from the APK instead of unpacked per weight
}

dependencies { testImplementation("junit:junit:4.13.2") }
