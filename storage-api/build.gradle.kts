// :storage-api — pure Kotlin cache contracts.
//
// Speaks the domain (Product, ProductId) so the ports read like storage's answer to the
// question "what does the app want?". No Room, no SQLDelight, no Android imports — those
// live one module deeper in :storage-impl.
//
// Anyone who wants to read cached data implements against these ports. Week 4 has one
// implementation (Room); Week 6 KMP swaps in a SQLDelight-backed one in commonMain.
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
    // Speaks domain types (Product, ProductId) — the port belongs to the domain vocabulary.
    api(project(":catalog-api"))

    // Flow / suspend fun in port signatures.
    implementation(libs.kotlinx.coroutines.core)
}
