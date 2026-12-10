import org.jetbrains.kotlin.gradle.targets.native.tasks.KotlinNativeHostTest

plugins {
    // Resolved by the owning build: build-logic when standalone, the host build's pluginManagement when embedded.
    alias(libs.plugins.lodge.build)
}

group = "com.mindera.lodge"
version = providers.gradleProperty("LIBRARY_VERSION").get()

// The exit drain test reruns its own binary as a child process.
tasks.withType<KotlinNativeHostTest>().configureEach {
    doFirst { environment("LODGE_TEST_BINARY", executable.absolutePath) }
}
