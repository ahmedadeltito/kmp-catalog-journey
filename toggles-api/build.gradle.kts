// :toggles-api — feature-flag contract, pure Kotlin. Zero third-party dependencies.
// The interface here is what production code injects; the concrete registry is behind
// :toggles-impl. Swapping in a Firebase Remote Config or LaunchDarkly backend in Week 4+
// means writing a new :toggles-impl and changing zero lines above.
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
