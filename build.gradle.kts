import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.targets.native.tasks.KotlinNativeHostTest

plugins {
    // Resolved by the owning build: build-logic when standalone, the host build's pluginManagement when embedded.
    alias(libs.plugins.lodge.build)
}

group = "com.mindera.lodge"
version = providers.gradleProperty("LIBRARY_VERSION").get()

kotlin {
    // Groups are created only for the targets the build convention declares.
    @OptIn(ExperimentalKotlinGradlePluginApi::class)
    applyHierarchyTemplate {
        common {
            group("commonJvm") {
                withJvm()
                withAndroidTarget()
            }
            // Both log to the JavaScript console.
            group("web") {
                withJs()
                withWasm()
            }
            // Every native target waits for queued logs at exit through atexit.
            group("native") {
                group("apple") { withApple() }
                // pthread_t is a 64-bit integer on both, so one pthread_self thread name covers them.
                group("linuxAndMingw") {
                    withLinux()
                    withMingw()
                }
                group("androidNative") { withAndroidNative() }
                // Can spawn processes, which the exit drain test needs.
                group("desktop") {
                    withMacos()
                    withLinux()
                    withMingw()
                }
            }
        }
    }

    sourceSets {
        commonMain {
            dependencies {
                implementation(libs.kotlinx.coroutines.core)
            }
        }
        commonTest {
            dependencies {
                implementation(kotlin("test"))
            }
        }
    }
}

// The exit drain test reruns its own binary as a child process.
tasks.withType<KotlinNativeHostTest>().configureEach {
    doFirst { environment("LODGE_TEST_BINARY", executable.absolutePath) }
}
