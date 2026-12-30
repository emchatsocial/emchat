plugins {
    kotlin("multiplatform")
    kotlin("plugin.compose")
    kotlin("plugin.serialization")
    id("org.jetbrains.compose")
}

// Turns the shared screens and logic into "Shared", which the Xcode project next door builds into the iPhone app.
kotlin {
    listOf(iosArm64(), iosSimulatorArm64()).forEach {
        it.binaries.framework {
            baseName = "Shared"
            isStatic = true
            binaryOption("bundleId", "social.emchat.shared")
        }
    }
    sourceSets.iosMain {
        kotlin.srcDir(rootDir.resolve("shared/kotlin"))
        dependencies {
            implementation("org.jetbrains.compose.ui:ui:1.13.0")
            implementation("org.jetbrains.compose.foundation:foundation:1.13.0")
            implementation("org.jetbrains.compose.animation:animation:1.13.0")
            implementation("org.jetbrains.compose.material3:material3:1.13.0")
            implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.13.0")
            implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0")
            implementation("io.coil-kt.coil3:coil-compose:3.7.0")
            implementation("io.coil-kt.coil3:coil-network-ktor3:3.7.0")
            implementation("io.ktor:ktor-client-darwin:3.6.3")
        }
    }
}