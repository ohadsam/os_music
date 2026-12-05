// :core = all the "brain" of SoundLikeIt as pure Kotlin (no Android imports; static-checks enforces it). Unit tested on the JVM.
plugins { id("org.jetbrains.kotlin.jvm") }
java { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }
dependencies { testImplementation(kotlin("test")) }
tasks.test { useJUnitPlatform() }
