// :analytics-plugin — the fan-out sink + AnalyticsModule (Week 5).
//
// Collects every @IntoSet AnalyticsSink contribution (usually one per platform/vendor:
// Firebase, Amplitude, a debug logger), wraps them in a fan-out sink, and exposes it.
// Features that want to emit an event depend on :analytics-api and inject AnalyticsSink;
// they never see the individual destinations.
plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.ksp)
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
    api(project(":analytics-api"))
    api(project(":plugin-api"))

    implementation(libs.kotlinx.coroutines.core)

    implementation(libs.dagger.core)
    implementation(libs.javax.inject)
    ksp(libs.dagger.compiler)

    testImplementation(libs.junit)
    testImplementation(libs.truth)
}
