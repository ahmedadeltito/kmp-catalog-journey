// :toggles-impl — in-memory implementation of :toggles-api. Pure Kotlin, so it can migrate
// to KMP in Week 6 with no rewrite.
//
// Week 5 refactor: no Dagger here. The `TogglesModule` moved to :toggles-plugin — this
// module now holds only the `InMemoryToggles` adapter and `ToggleOverrides` value class.
//
// A future :toggles-impl-remote (Firebase Remote Config, LaunchDarkly, etc.) would live
// alongside this module. The plugin decides which impl to wire.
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

dependencies {
    api(project(":toggles-api"))

    testImplementation(libs.junit)
    testImplementation(libs.truth)
}
