# Lodge
A simple, lightweight, straight to the point logging library for Kotlin Multiplatform.

[![Pure Kotlin](https://img.shields.io/badge/100%25-kotlin-blue.svg)](https://kotlinlang.org/)

Out of the box, the library provides platform-specific loggers for Logcat, NSLog, OSLog and the JavaScript console, but it's easy to extend and configure more.

## Platforms
---

| Platform | Targets | Appenders |
|---|---|---|
| All | | `PrintAppender`, `ColorPrintAppender` |
| Android | `android` | `LogcatAppender` |
| JVM | `jvm` | |
| Apple | iOS, macOS, tvOS and watchOS | `OSAppender`, `NSAppender` |
| Linux | `linuxX64`, `linuxArm64` | |
| Windows | `mingwX64` | |
| Android Native | `androidNativeArm32`, `androidNativeArm64`, `androidNativeX86`, `androidNativeX64` | `LogcatAppender` |
| Web | `js`, `wasmJs` (browser and Node.js) | `ConsoleAppender` |

## Usage
---

Two easy steps:

 1. Install any `Appender` you want on your application.
 2. Call `LOG`'s methods everywhere throughout your app.

 ### Example

```kotlin
LOG.i("MyTag", "Hello World")
```

### Appender
---
You can control what will be logged based on severity.
For example, if you only want an `Appender` to receive logs `WARN` and up, you can configure it by setting the `minLogLevel` of the `Appender`. 

## Installation
---
Lodge is published to [GitHub Packages](https://github.com/Mindera/Lodge/packages), which requires authentication even for public packages. Use a personal access token with the `read:packages` scope.

```kotlin
repositories {
    maven {
        url = uri("https://maven.pkg.github.com/Mindera/Lodge")
        credentials {
            username = providers.gradleProperty("gpr.user").orNull ?: System.getenv("GITHUB_ACTOR")
            password = providers.gradleProperty("gpr.key").orNull ?: System.getenv("GITHUB_TOKEN")
        }
    }
}
```

```kotlin
commonMain {
    dependencies {
        implementation("com.mindera.lodge:Lodge:1.0.0")
    }
}
```

## iOS XCFramework (test artifact)
---
> **For evaluation only.** The XCFramework exists so that any team curious about Kotlin Multiplatform can try a real KMP artifact in an iOS app. It isn't a supported product: its API can change between releases and it comes with no compatibility guarantees.

Add it with Swift Package Manager, either in Xcode with **File > Add Package Dependencies** or in your `Package.swift`:

```swift
dependencies: [
    .package(url: "https://github.com/Mindera/Lodge.git", from: "1.0.0")
]
```

No authentication is needed. It needs iOS 12.0 or later, and the framework is static.

Only release tags can be used, not `main`: [KMMBridge](https://github.com/touchlab/KMMBridge) generates `Package.swift` for each release and commits it to that tag only. The binary is attached to the GitHub release, so it never enters the repository.

Then use it from Swift:

```swift
import Lodge

LOG.shared.add(appender: OSAppender())
LOG.shared.i(tag: "MyTag", text: "Hello World")
LOG.shared.d(tag: "MyTag", message: { "Built only when an appender accepts it" })
```

Before you try it:

- **It includes its own Kotlin runtime.** If your app already uses a KMP framework, add Lodge to that shared module rather than using this XCFramework.

## Building

The module applies a single neutral build convention, `com.mindera.lodge.build`, which owns toolchains, platform targets, the source set hierarchy, Android configuration and publishing. The module script keeps dependencies, the library identity (`com.mindera.lodge`) and the exit drain test setup.

The owning build decides which implementation provides that plugin:

- **Standalone:** `settings.gradle.kts` includes `build-logic`, which ships the default implementation. Run `./gradlew build` here.
- **Embedded:** a host build (for example as a Gradle subproject) supplies its own implementation through its `pluginManagement`. Lodge's `build-logic` is not included, so exactly one implementation is resolved. It must also declare the source set hierarchy and, for Apple targets, the `oslog` cinterop, as `LodgeBuildPlugin` does. The plugin can have any id: map `lodge-build` to it in the host's `libs` catalog, without a version.

## Publishing
---
1. Bump `LODGE_VERSION` in `gradle.properties`, because GitHub Packages rejects a version that already exists.
2. Run the [Publish workflow](.github/workflows/publish.yml) from the Actions tab on `main`.

The workflow publishes to GitHub Packages, creates the GitHub release, attaches the XCFramework, and tags a commit containing the generated `Package.swift`. Don't create the tag or the release by hand.

Publishing is part of the standalone convention in `build-logic`, so an embedding build doesn't inherit it.

# License


    Copyright (c) 2022 Mindera - Software Craft

    Licensed under the Apache License, Version 2.0 (the "License");
    you may not use this file except in compliance with the License.
    You may obtain a copy of the License at

       http://www.apache.org/licenses/LICENSE-2.0

    Unless required by applicable law or agreed to in writing, software
    distributed under the License is distributed on an "AS IS" BASIS,
    WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
    See the License for the specific language governing permissions and
    limitations under the License.
