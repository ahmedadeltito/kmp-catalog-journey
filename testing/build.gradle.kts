// :testing — shared fixtures every module's unit tests can lean on.
//
// This is what "wide-boundary testing" looks like at module scale: instead of every module
// hand-rolling a FakeProductRepository or a SampleProducts list, they share one canonical set.
// When the domain model gains a field, we update the sample data once and every downstream
// test picks it up.
//
// Deliberately a `main` sourceset (not a `testFixtures` block) so any module can depend on it
// via `testImplementation(project(":testing"))` — including modules that don't have Java's
// java-library plugin applied.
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
    api(project(":catalog-api"))                       // fixtures return Product / FakeProductRepository → transitive to consumers
    api(project(":storage-api"))                       // InMemory{Product,Favorite}Cache implement the ports here
    api(libs.kotlinx.coroutines.core)
    api(libs.kotlinx.coroutines.test)                  // MainDispatcherRule uses UnconfinedTestDispatcher
    api(libs.junit)                                    // @Rule / TestRule
    api(libs.turbine)                                  // Contract tests inline `Flow.test { }`
    api(libs.truth)                                    // assertions inside the contract classes

    testImplementation(libs.kotlinx.coroutines.test)
}
