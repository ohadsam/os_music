// :app = Compose UI + Android glue. Logic that can be pure lives in :core.
import groovy.json.JsonSlurper

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("app.cash.paparazzi")
}

// version.json is the single source of truth (bump-version.mjs edits it).
val ver = JsonSlurper().parse(rootProject.file("version.json")) as Map<*, *>

android {
    namespace = "com.ohadsam.osmusic"
    testOptions { unitTests { isIncludeAndroidResources = true } }
    compileSdk = 35
    defaultConfig {
        applicationId = "com.ohadsam.osmusic" // never changes: in-place updates depend on it
        minSdk = 28
        targetSdk = 35
        versionCode = (ver["versionCode"] as Number).toInt()
        versionName = ver["version"] as String
    }
    // Signing: the committed shared key (stable in-place updates) unless the four KEYSTORE_* env vars are set. See docs/RELEASING.md.
    signingConfigs {
        create("release") {
            storeFile = file(System.getenv("KEYSTORE_FILE") ?: rootProject.file("keystore/os-music-release.jks").path)
            storePassword = System.getenv("KEYSTORE_PASSWORD") ?: "osmusic-shared"
            keyAlias = System.getenv("KEY_ALIAS") ?: "osmusic"
            keyPassword = System.getenv("KEY_PASSWORD") ?: "osmusic-shared"
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("release")
        }
        debug { signingConfig = signingConfigs.getByName("release") }
    }
    buildFeatures { compose = true; buildConfig = true }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17; isCoreLibraryDesugaringEnabled = true }
    packaging { resources { excludes += setOf("META-INF/INDEX.LIST", "META-INF/DEPENDENCIES", "META-INF/LICENSE*", "META-INF/NOTICE*", "META-INF/*.kotlin_module") } }
    kotlinOptions { jvmTarget = "17" }
    lint { warningsAsErrors = false; abortOnError = true; checkReleaseBuilds = false }
}

tasks.withType<Test>().configureEach { testLogging { exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL; events("failed") } }

dependencies {
    implementation(project(":core"))
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-guava:1.9.0")
    implementation("androidx.media3:media3-exoplayer:1.5.0")
    implementation("androidx.media3:media3-session:1.5.0")
    implementation("androidx.media:media:1.7.0") // MediaSessionCompat.Token type: the platform token handed to ClockWise (NowPlaying.kt)
    implementation("androidx.work:work-runtime-ktx:2.9.1") // saving songs on the phone (waits for Wi-Fi, survives the app closing)
    implementation("io.coil-kt:coil-compose:2.7.0") // search-result pictures
    implementation("androidx.glance:glance-appwidget:1.1.1") // home-screen widgets
    implementation("com.github.TeamNewPipe:NewPipeExtractor:v0.27.1") // YouTube search + audio streams, no API key (GPL-3.0, personal use)
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs_nio:2.1.4")
    debugImplementation("androidx.compose.ui:ui-tooling")
    testImplementation(kotlin("test"))
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.14.1")
    testImplementation(platform("androidx.compose:compose-bom:2024.12.01"))
    testImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
