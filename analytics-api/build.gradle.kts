// :analytics-api — port + event model for analytics (Week 5 cross-cutting plugin).
//
// Pure Kotlin. Every feature depends on this module to emit events; the concrete sink
// (Firebase, Amplitude, a debug logger) lives in :analytics-plugin.
plugins {
    alias(libs.plugins.kotlin.jvm)
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}
