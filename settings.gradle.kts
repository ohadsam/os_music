// :core is pure Kotlin/JVM and always builds (tests run without an Android SDK).
// The Android modules are included only where an SDK exists (CI, a dev machine), so the sandbox can still run :core:test.
pluginManagement {
    repositories { mavenCentral(); gradlePluginPortal(); google {
            content { includeGroupByRegex("com\\.android.*"); includeGroupByRegex("com\\.google.*"); includeGroupByRegex("androidx.*") }
        } }
    plugins {
        id("org.jetbrains.kotlin.jvm") version "2.0.21"
        id("org.jetbrains.kotlin.android") version "2.0.21"
        id("org.jetbrains.kotlin.plugin.compose") version "2.0.21"
        id("com.android.application") version "8.7.3"
        id("app.cash.paparazzi") version "1.3.5"
    }
}
dependencyResolutionManagement {
    repositories { mavenCentral(); google {
            content { includeGroupByRegex("com\\.android.*"); includeGroupByRegex("com\\.google.*"); includeGroupByRegex("androidx.*") }
        }
        // NewPipeExtractor (YouTube without an API key) is published only on JitPack.
        maven("https://jitpack.io") { content { includeGroupByRegex("com\\.github\\..*") } } }
}
rootProject.name = "os-music"
include(":core")
val hasAndroidSdk = System.getenv("ANDROID_HOME") != null || System.getenv("ANDROID_SDK_ROOT") != null || file("local.properties").exists()
if (hasAndroidSdk) include(":app")
