// :toggles-impl — in-memory implementation of :toggles-api plus the Dagger module that binds
// it. Pure Kotlin, so it can migrate to KMP in Week 6 with no rewrite.
//
// Week 4+ can add a :toggles-impl-remote alongside this one for Firebase Remote Config /
// LaunchDarkly. The kernel decides which one to include.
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
    api(project(":toggles-api"))

    implementation(libs.dagger.core)
    implementation(libs.javax.inject)
    ksp(libs.dagger.compiler)

    testImplementation(libs.junit)
    testImplementation(libs.truth)
}
