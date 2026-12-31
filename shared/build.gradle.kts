// The rules of Madder, written once in Kotlin. The Android app uses the JVM build. The iPhone app can use the
// iOS framework later, built on a Mac with Xcode (Kotlin cannot build that part on Linux).
plugins {
    kotlin("multiplatform") version "2.0.21"
}

repositories { maven { url = uri("https://repo1.maven.org/maven2") } }

kotlin {
    jvm { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }
    iosArm64(); iosSimulatorArm64(); iosX64()
    sourceSets {
        commonTest.dependencies { implementation(kotlin("test")) }
    }
}

// Lets a script hand the tests a code made by another game, and collect the code this engine makes.
tasks.withType<Test> {
    for (k in listOf("MADDER_CODE_OUT", "MADDER_SWIFT_CODE")) System.getenv(k)?.let { systemProperty(k, it) }
    outputs.upToDateWhen { false }
}
