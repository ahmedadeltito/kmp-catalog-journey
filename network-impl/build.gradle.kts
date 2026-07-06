// :network-impl — the one place Retrofit / OkHttp are allowed to live.
//
// Week 5 refactor: Dagger is gone from this module. The `@Module` moved to :network-plugin,
// which now handles the wiring; this module holds nothing but the Retrofit-backed
// adapter class. That's the "pure adapter" outcome the Hexagonal & Plugin Architecture
// doc calls for: -impl is Kotlin + libraries (Retrofit, OkHttp, Moshi), no DI framework.
//
// Downstream (:catalog-impl and up) still sees only the abstractions from :network-api.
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
    api(project(":network-api"))

    implementation(libs.retrofit.core)
    implementation(libs.retrofit.converter.moshi)
    implementation(libs.okhttp.core)
    implementation(libs.okhttp.logging)
    implementation(libs.moshi.core)
}
