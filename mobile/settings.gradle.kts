pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
}
rootProject.name = "EMChat"

// The screens and all logic live in shared/. "desktop" runs them in a window on this computer,
// "app" is the Android app. The Android part needs Google's SDK, so it only joins once that is installed.
include(":desktop")

// The iPhone part joins with -Pios: a Mac builds it (see ios/iPhone), other computers can only check its code.
if (providers.gradleProperty("ios").isPresent) include(":ios")
else if (System.getenv("ANDROID_HOME")?.let { File(it, "platforms").isDirectory } == true) include(":app")
