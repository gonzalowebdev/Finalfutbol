plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.gonzalowebdev.finalfutbol"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.gonzalowebdev.finalfutbol"
        minSdk = 24
        targetSdk = 34
        versionCode = 100 + (System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 0)
        versionName = "1.0"
        buildConfigField("String", "API_KEY", "\"${System.getenv("FOOTBALL_API_KEY") ?: ""}\"")
    }

    buildFeatures { buildConfig = true }

    // Clave fija: todas las versiones se firman igual y se instalan una encima de otra
    signingConfigs {
        create("release") {
            storeFile = file("release.keystore")
            storePassword = "finalfutbol"
            keyAlias = "finalfutbol"
            keyPassword = "finalfutbol"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}
