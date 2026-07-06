// :network-plugin — the wiring layer for the network plugin (Week 5).
//
// This is where NetworkModule + KernelPlugin live. The `-impl` module holds the concrete
// RetrofitServiceFactory class (pure Kotlin, no Dagger annotations); this module tells
// Dagger how to build one and hands the result to consumers via NetworkComponent.
//
// Dependency arrows:
//   :network-plugin  →  :network-impl  →  :network-api
//                    ↘  :network-api
// Nothing depends on this module directly — the kernel includes NetworkModule and reads
// NetworkComponent through the plugin object.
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
    api(project(":network-api"))
    api(project(":plugin-api"))
    implementation(project(":network-impl"))

    // Plugin defines a Dagger @Module and calls into -impl to construct the adapter.
    implementation(libs.dagger.core)
    implementation(libs.javax.inject)
    ksp(libs.dagger.compiler)

    testImplementation(libs.junit)
    testImplementation(libs.truth)
}
