// :shared-api — cross-feature ports (Week 5).
//
// Pure Kotlin. Holds interfaces that features use to talk to each other WITHOUT compile-time
// coupling. The canonical example is `ProductLookupPort`: cart needs to know a product's
// display name and price, but the cart feature shouldn't `implementation(project(":catalog-api"))`
// — that would make cart depend on catalog's entire domain model.
//
// Instead, cart depends on this module for the port, and :catalog-plugin (in Week 5) provides
// an adapter that fulfills the port using the catalog's own repository. The direction of the
// dependency arrow is: feature-cart → shared-api ← catalog-plugin.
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
    implementation(libs.kotlinx.coroutines.core)
}
