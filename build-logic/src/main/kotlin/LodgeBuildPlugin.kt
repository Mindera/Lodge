import co.touchlab.kmmbridge.KmmBridgeExtension
import com.android.build.gradle.LibraryExtension
import com.vanniktech.maven.publish.MavenPublishBaseExtension
import org.gradle.api.JavaVersion
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.publish.PublishingExtension
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget
import org.jetbrains.kotlin.gradle.targets.js.dsl.ExperimentalWasmDsl

/**
 * Default Lodge build convention, used when Lodge is built on its own.
 *
 * Deliberately pinned to Kotlin 1.9 and AGP 8 targeting Java 8 and minSdk 16, so Lodge stays usable from older projects.
 * Owns toolchains, platform targets, the source set hierarchy, Android configuration and distribution. Dependencies, library identity and the exit drain test setup stay in the module script.
 * Distribution lives here because only the standalone build publishes Lodge, so an embedding build never has to carry it.
 */
class LodgeBuildPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("org.jetbrains.kotlin.multiplatform")
        pluginManager.apply("com.android.library")
        pluginManager.apply("com.vanniktech.maven.publish")
        extensions.configure<KotlinMultiplatformExtension> {
            jvmToolchain(11)
            androidTarget {
                publishLibraryVariants("release")
                compilations.all { kotlinOptions.jvmTarget = "1.8" }
            }
            jvm {
                compilations.all { kotlinOptions.jvmTarget = "1.8" }
            }
            // Tests run on Node.js only: browser tests need Chrome, and the console code they would cover is the same.
            js {
                browser { testTask { enabled = false } }
                nodejs()
            }
            @OptIn(ExperimentalWasmDsl::class)
            wasmJs {
                browser { testTask { enabled = false } }
                nodejs()
            }
            // No wasmWasi: coroutines only publishes it from 1.9.0, which needs Kotlin 2.0.
            linuxX64()
            linuxArm64()
            mingwX64()
            androidNativeArm32()
            androidNativeArm64()
            androidNativeX86()
            androidNativeX64()
            val ios = listOf(iosX64(), iosArm64(), iosSimulatorArm64())
            macosX64()
            macosArm64()
            tvosX64()
            tvosArm64()
            tvosSimulatorArm64()
            watchosX64()
            watchosArm32()
            watchosArm64()
            watchosSimulatorArm64()
            watchosDeviceArm64()
            // Apple targets log through os_log.
            targets.withType(KotlinNativeTarget::class.java).matching { it.konanTarget.family.isAppleFamily }.configureEach {
                compilations.getByName("main").cinterops.create("oslog") {
                    if (this@configureEach.name == "iosArm64") compilerOpts("-D__is_target_environment(x)=0")
                }
            }
            // The XCFramework stays an iOS-only test artifact.
            ios.forEach {
                it.binaries.framework {
                    baseName = "Lodge"
                    isStatic = true
                }
            }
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
        }
        extensions.configure<LibraryExtension> {
            namespace = "com.mindera.lodge"
            compileSdk = 33
            defaultConfig {
                minSdk = 16
            }
            compileOptions {
                sourceCompatibility = JavaVersion.VERSION_1_8
                targetCompatibility = JavaVersion.VERSION_1_8
            }
        }
        // Builds the XCFramework, uploads it to the GitHub release and generates Package.swift for the release tag.
        pluginManager.apply("co.touchlab.kmmbridge.github")
        extensions.configure<KmmBridgeExtension> {
            gitHubReleaseArtifacts()
            spm(swiftToolVersion = "5.9") {
                iOS { v("12") }
            }
        }
        extensions.configure<MavenPublishBaseExtension> {
            // Lowercase artifactId, so consumers depend on com.mindera:lodge whatever the project is called.
            coordinates(artifactId = "lodge")
            publishToMavenCentral()
            // Signing is only required by Maven Central, so local publishing works without a key.
            if (providers.gradleProperty("signingInMemoryKey").isPresent) signAllPublications()
            pom {
                name.set("Lodge")
                description.set("A simple, lightweight, straight to the point logging library for Kotlin Multiplatform.")
                inceptionYear.set("2022")
                url.set("https://github.com/Mindera/Lodge")
                licenses {
                    license {
                        name.set("The Apache License, Version 2.0")
                        url.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
                        distribution.set("repo")
                    }
                }
                developers {
                    developer {
                        id.set("mindera")
                        name.set("Mindera")
                        url.set("https://mindera.com")
                    }
                }
                scm {
                    url.set("https://github.com/Mindera/Lodge")
                    connection.set("scm:git:git://github.com/Mindera/Lodge.git")
                    developerConnection.set("scm:git:ssh://git@github.com/Mindera/Lodge.git")
                }
            }
        }
        extensions.configure<PublishingExtension> {
            repositories {
                maven {
                    name = "GitHubPackages"
                    url = uri("https://maven.pkg.github.com/Mindera/Lodge")
                    credentials {
                        username = providers.gradleProperty("gpr.user").orNull ?: System.getenv("GITHUB_ACTOR")
                        password = providers.gradleProperty("gpr.key").orNull ?: System.getenv("GITHUB_TOKEN")
                    }
                }
            }
        }
    }
}
