plugins {
    kotlin("jvm")
    kotlin("plugin.compose")
    kotlin("plugin.serialization")
    id("org.jetbrains.compose")
}

kotlin {
    jvmToolchain(21)
    sourceSets["main"].kotlin.srcDirs(rootDir.resolve("shared/kotlin"), rootDir.resolve("shared/jvm"))
}
sourceSets["main"].resources.srcDir(rootDir.resolve("shared/assets"))

dependencies {
    implementation(compose.desktop.currentOs)
    implementation("org.jetbrains.compose.material3:material3:1.13.0")
    implementation("com.squareup.okhttp3:okhttp:5.5.1")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.13.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.11.0")
    implementation("io.coil-kt.coil3:coil-compose:3.7.0")
    implementation("io.coil-kt.coil3:coil-network-okhttp:3.7.0")
}

compose.desktop.application.mainClass = "MainKt"

// Writes down everything the program needs, so the preview window can start without Gradle.
tasks.register("ready") {
    dependsOn("classes")
    val parts = sourceSets["main"].runtimeClasspath
    val file = layout.buildDirectory.file("run.txt")
    inputs.files(parts)
    outputs.file(file)
    doLast { file.get().asFile.writeText("-cp\n\"" + parts.joinToString(File.pathSeparator).replace("\\", "/") + "\"\n") }
}
