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

        val appleMain = create("appleMain") {
            dependsOn(commonMain.get())
        }
        val applePlatforms = listOf("ios", "macos", "tvos", "watchos")
        matching { set -> set.name.endsWith("Main") && applePlatforms.any { set.name.startsWith(it) } }.configureEach {
            dependsOn(appleMain)
        }

        // Shared by the JS and Wasm targets, which both log to the JavaScript console.
        val webMain = create("webMain") {
            dependsOn(commonMain.get())
        }
        val webTest = create("webTest") {
            dependsOn(commonTest.get())
        }
        matching { it.name == "jsMain" || it.name == "wasmJsMain" }.configureEach {
            dependsOn(webMain)
        }
        matching { it.name == "jsTest" || it.name == "wasmJsTest" }.configureEach {
            dependsOn(webTest)
        }

        commonTest {
            dependencies {
                implementation(kotlin("test"))
            }
        }
    }
}
