plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.easyvolume.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.easyvolume.app"
        minSdk = 26
        targetSdk = 35
        // Every CI build gets a higher versionCode, so updates install over the old app.
        // +7: the repo was recreated, and the last build of the old repo was 7.
        val build = (System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 0) + 7
        versionCode = build
        versionName = "1.0.$build"
    }

    // Always the same key, so new builds install over the old app. Never change it.
    signingConfigs {
        create("easyvolume") {
            // The key is not in the repo: the build writes it from the repository secrets.
            storeFile = file(System.getenv("SIGNING_KEYSTORE") ?: "signing.jks")
            storePassword = System.getenv("SIGNING_STORE_PASSWORD")
            keyAlias = System.getenv("SIGNING_KEY_ALIAS")
            keyPassword = System.getenv("SIGNING_KEY_PASSWORD")
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("easyvolume")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("easyvolume")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.09.00")
    implementation(composeBom)

    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.profileinstaller:profileinstaller:1.3.1")
}
