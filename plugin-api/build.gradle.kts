// :plugin-api — the KernelPlugin contract (Week 5). Pure Kotlin, zero deps.
//
// Split out of :di-core specifically so JVM-only plugin modules (:network-plugin,
// :toggles-plugin, :catalog-plugin, :analytics-plugin, :deep-links-plugin) can depend on
// KernelPlugin without pulling in the Android runtime that :di-core needs for its
// AppViewModelFactory.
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
