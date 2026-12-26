plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.example"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.aistudio.tartil.qrmzkx"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
    }

    signingConfigs {

    create("debugConfig") {
        storeFile = file("${rootDir}/debug.keystore")
        storePassword = "android"
        keyAlias = "androiddebugkey"
        keyPassword = "android"
    }

    create("release") {
        storeFile = rootProject.file(
            providers.gradleProperty("MYAPP_UPLOAD_STORE_FILE").get()
        )

        storePassword = providers.gradleProperty("MYAPP_UPLOAD_STORE_PASSWORD").get()
        keyAlias = providers.gradleProperty("MYAPP_UPLOAD_KEY_ALIAS").get()
        keyPassword = providers.gradleProperty("MYAPP_UPLOAD_KEY_PASSWORD").get()
    }
}

    buildTypes {

    debug {
        signingConfig = signingConfigs.getByName("debugConfig")
    }

    release {
        isMinifyEnabled = true
        isShrinkResources = true

        signingConfig = signingConfigs.getByName("release")

        proguardFiles(
            getDefaultProguardFile("proguard-android-optimize.txt"),
            "proguard-rules.pro"
        )
    }
}

    androidResources {
        noCompress += listOf("opus", "mp3", "m4a", "ogg", "wav")
        localeFilters += listOf("fa", "ar", "en")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    // implementation(libs.androidx.ui.tooling.preview) // unused in runtime APK
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    // implementation(libs.androidx.navigation.compose) // unused; tab navigation uses state + BackHandler
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.serialization.json)

    // AndroidX Media3 (ExoPlayer + MediaSessionService + SimpleCache)
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.session)
    implementation(libs.androidx.media3.datasource)
    implementation(libs.androidx.media3.database)
    implementation(libs.androidx.media3.common)

    // Offline Persian Speech Recognition (Vosk Android + JNA AAR)
    implementation(libs.vosk.android)
    implementation(libs.jna) {
        artifact {
            type = "aar"
        }
    }

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
}
