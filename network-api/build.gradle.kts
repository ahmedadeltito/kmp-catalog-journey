// :network-api — thin contract for building an HTTP client. Zero framework imports.
// Concrete Retrofit/OkHttp wiring lives in :network-impl, which is the ONLY place those types
// are allowed to appear. This split means Week 6's KMP migration can swap in Ktor by writing a
// new :network-impl-ktor module without changing anything above.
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
