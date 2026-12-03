import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget
import org.jetbrains.kotlin.konan.target.Family
import org.jetbrains.kotlin.gradle.targets.js.ir.KotlinJsIrTarget

plugins {
    // Resolved by the owning build: build-logic when standalone, the host build's pluginManagement when embedded.
    alias(libs.plugins.lodge.build)
}

group = "com.mindera.lodge"
version = providers.gradleProperty("LIBRARY_VERSION").get()

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                implementation(libs.kotlinx.coroutines.core)
            }
        }

        val commonJvm by creating {
            dependsOn(commonMain.get())
        }

        // Targets are chosen by the build convention, so only wire up the source sets that exist.
        matching { it.name == "androidMain" || it.name == "jvmMain" }.configureEach {
            dependsOn(commonJvm)
        }

        commonTest {
            dependencies {
                implementation(kotlin("test"))
            }
        }
    }

    // Wired by target type, so any target the build convention declares picks these up.
    // Shared by every native target, which all wait for queued logs at exit through atexit.
    val nativeMain = sourceSets.create("nativeMain") {
        dependsOn(sourceSets.commonMain.get())
    }

    val appleMain = sourceSets.create("appleMain") {
        dependsOn(nativeMain)
    }
    targets.withType<KotlinNativeTarget>().matching { it.konanTarget.family.isAppleFamily }.configureEach {
        compilations.getByName("main").defaultSourceSet.dependsOn(appleMain)
    }

    // Shared by the JS and Wasm targets, which both log to the JavaScript console.
    val webMain = sourceSets.create("webMain") {
        dependsOn(sourceSets.commonMain.get())
    }
    val webTest = sourceSets.create("webTest") {
        dependsOn(sourceSets.commonTest.get())
    }
    targets.withType<KotlinJsIrTarget>().configureEach {
        compilations.getByName("main").defaultSourceSet.dependsOn(webMain)
        compilations.getByName("test").defaultSourceSet.dependsOn(webTest)
    }

    // Shared by the Linux and Windows targets, which log through the print appenders.
    val linuxAndMingwMain = sourceSets.create("linuxAndMingwMain") {
        dependsOn(nativeMain)
    }
    targets.withType<KotlinNativeTarget>().matching { it.konanTarget.family in setOf(Family.LINUX, Family.MINGW) }.configureEach {
        compilations.getByName("main").defaultSourceSet.dependsOn(linuxAndMingwMain)
    }

    // Shared by the Android Native targets, which log to Logcat through the NDK.
    val androidNativeMain = sourceSets.create("androidNativeMain") {
        dependsOn(nativeMain)
    }
    targets.withType<KotlinNativeTarget>().matching { it.konanTarget.family == Family.ANDROID }.configureEach {
        compilations.getByName("main").defaultSourceSet.dependsOn(androidNativeMain)
    }
}
