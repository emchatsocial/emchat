import java.util.Properties

plugins {
    id("com.android.application")
    kotlin("plugin.compose")
    kotlin("plugin.serialization")
}

// The signing key for the Play Store stays outside the project: key.properties names the file and is never shared.
val signing = rootDir.resolve("key.properties").takeIf { it.exists() }?.let { file -> Properties().apply { file.inputStream().use(::load) } }

android {
    namespace = "social.emchat"
    compileSdk { version = release(37) { minorApiLevel = 2 } }
    buildToolsVersion = "37.0.0"

    defaultConfig {
        applicationId = "social.emchat"
        minSdk = 28
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"
        buildConfigField("String", "SERVER", "\"https://emchat.social\"")
    }

    signingConfigs {
        if (signing != null) create("store") {
            storeFile = file(signing.getProperty("file"))
            storePassword = signing.getProperty("storePassword")
            keyAlias = signing.getProperty("alias")
            keyPassword = signing.getProperty("keyPassword")
        }
    }

    buildTypes {
        debug {
            // Installs next to the real app and talks to the private test copy on this computer.
            applicationIdSuffix = ".test"
            buildConfigField("String", "SERVER", "\"http://10.0.2.2:8131\"")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.findByName("store")
        }
        // The same shrunken app as in the store, but against the private test copy, to try before a release.
        create("check") {
            initWith(getByName("release"))
            applicationIdSuffix = ".check"
            signingConfig = signingConfigs.getByName("debug")
            buildConfigField("String", "SERVER", "\"http://10.0.2.2:8131\"")
            matchingFallbacks += "release"
        }
        // To try on a real phone with the real EMChat, before there is a key for the store.
        create("beta") {
            initWith(getByName("release"))
            applicationIdSuffix = ".beta"
            versionNameSuffix = "-beta"
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += "release"
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    sourceSets["check"].apply {
        manifest.srcFile("src/debug/AndroidManifest.xml")
        res.directories.add("src/debug/res")
    }
    sourceSets["main"].apply {
        kotlin.directories.add(rootDir.resolve("shared/kotlin").path)
        kotlin.directories.add(rootDir.resolve("shared/jvm").path)
        assets.directories.add(rootDir.resolve("shared/assets").path)
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.12.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.13.1")
    implementation("androidx.core:core-ktx:1.20.0")
    implementation("androidx.work:work-runtime:2.12.0")
    implementation("com.squareup.okhttp3:okhttp:5.5.1")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.13.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0")
    implementation("io.coil-kt.coil3:coil-compose:3.7.0")
    implementation("io.coil-kt.coil3:coil-network-okhttp:3.7.0")
}
