// :catalog-plugin — Dagger wiring for the catalog plugin (Week 5 refactor).
//
// Holds:
//   * CatalogModule (moved from :catalog-impl) — builds the decorator chain, repositories,
//     and use cases via @Provides.
//   * CatalogDependencies (a fan-in interface aggregating NetworkComponent + StorageComponent
//     + TogglesComponent). Lives here because -api modules aren't allowed to reference sibling
//     -apis.
//   * CatalogPlugin (KernelPlugin<CatalogDependencies, CatalogComponent>) — the plugin entry.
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
    api(project(":catalog-api"))
    api(project(":plugin-api"))
    implementation(project(":catalog-impl"))

    api(project(":network-api"))
    api(project(":storage-api"))
    api(project(":toggles-api"))
    api(project(":shared-api"))

    implementation(libs.kotlinx.coroutines.core)

    implementation(libs.dagger.core)
    implementation(libs.javax.inject)
    ksp(libs.dagger.compiler)

    testImplementation(project(":testing"))
    testImplementation(libs.junit)
    testImplementation(libs.truth)
    testImplementation(libs.turbine)
    testImplementation(libs.kotlinx.coroutines.test)
}
