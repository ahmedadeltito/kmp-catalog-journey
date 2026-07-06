// :deep-links-plugin — the DeepLinkDispatcher + DeepLinksModule (Week 5).
//
// Collects every @IntoMap<String, DeepLinkHandler> contribution from feature plugins and
// exposes a dispatcher over them. Features don't have to touch a central registry to
// register a new deep link — they add a @IntoMap binding in their -plugin and it works.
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
    api(project(":deep-links-api"))
    api(project(":plugin-api"))

    implementation(libs.dagger.core)
    implementation(libs.javax.inject)
    ksp(libs.dagger.compiler)

    testImplementation(libs.junit)
    testImplementation(libs.truth)
}
