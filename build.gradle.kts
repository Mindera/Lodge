import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget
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

    // Wired by target type, so any Apple or web target the build convention declares picks these up.
    val appleMain = sourceSets.create("appleMain") {
        dependsOn(sourceSets.commonMain.get())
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
}
