// :catalog-api — pure Kotlin domain contract.
// The rule that keeps everything downstream honest: NO Android imports, NO framework imports,
// NO third-party dependencies beyond coroutines. If this file grows a new dep, it's a smell.
//
// Week 3B specifically: no Dagger. Use cases here are plain Kotlin classes; `:catalog-impl`'s
// `CatalogModule` teaches Dagger how to build them via `@Provides` methods. That way this
// module stays framework-free and can migrate to KMP in Week 6 without pulling Dagger along.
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
    // `suspend fun` in ports needs the coroutines runtime at compile time.
    implementation(libs.kotlinx.coroutines.core)

    testImplementation(project(":testing"))
    testImplementation(libs.junit)
    testImplementation(libs.truth)
    testImplementation(libs.kotlinx.coroutines.test)
}
