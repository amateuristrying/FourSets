import java.util.Properties

plugins {
    // AGP 9 compiles Kotlin itself; no separate kotlin-android plugin.
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

// Release signing comes from foursets-android/keystore.properties (never committed):
//   storeFile=/absolute/path/to/foursets-release.jks
//   storePassword=…  keyAlias=foursets  keyPassword=…
// or, in CI (.github/workflows/android-release.yml), from the environment:
//   FOURSETS_KEYSTORE_PATH, FOURSETS_KEYSTORE_PASSWORD, FOURSETS_KEY_ALIAS, FOURSETS_KEY_PASSWORD.
// Without either, release builds are produced unsigned.
val keystoreProperties = Properties().apply {
    val file = rootProject.file("keystore.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}
val envKeystore = System.getenv("FOURSETS_KEYSTORE_PATH")?.let { file(it) }?.takeIf { it.exists() }

android {
    namespace = "com.foursets.app"
    // Compose BOM 2026.11 compiles against the Android 17 QPR2 SDK.
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "com.foursets.app"
        minSdk = 26
        targetSdk = 36
        // CI passes -PversionCode / -PversionName from the release tag.
        versionCode = (findProperty("versionCode") as String?)?.toInt() ?: 1
        versionName = (findProperty("versionName") as String?) ?: "1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (keystoreProperties.containsKey("storeFile")) {
            create("release") {
                storeFile = file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        } else if (envKeystore != null) {
            create("release") {
                storeFile = envKeystore
                storePassword = System.getenv("FOURSETS_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("FOURSETS_KEY_ALIAS")
                keyPassword = System.getenv("FOURSETS_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            // R8 removes unused code (most of the extended icon set) and resources.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfigs.findByName("release")?.let { signingConfig = it }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
    }
    androidResources {
        // Packed geometry and particle masks are read straight into buffers.
        noCompress += "bin"
    }
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.animation)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons)
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)

    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.health.connect)

    testImplementation(libs.junit)

    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.test.ext.junit)
    debugImplementation(libs.compose.ui.test.manifest)
}
