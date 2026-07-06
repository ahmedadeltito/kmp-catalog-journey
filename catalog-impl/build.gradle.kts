// :catalog-impl — the ONE Product adapter. Depends on :catalog-api (implements the port) and
// :network-api (talks to the world via ServiceFactory). Zero Android imports — the platform
// leaks (Log, Context) live one layer up in :kernel.
//
// Rule to enforce with every review: nothing in :catalog-impl may `import android.*`.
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
    implementation(project(":network-api"))
    implementation(project(":storage-api"))
    implementation(project(":toggles-api"))

    implementation(libs.retrofit.core)       // @GET / @Path / Response<T>
    implementation(libs.moshi.core)          // @JsonClass / @Json on ProductDto
    ksp(libs.moshi.kotlin.codegen)           // generates ProductDtoJsonAdapter at build time

    implementation(libs.kotlinx.coroutines.core)

    // Dagger — CatalogModule + @Inject on repositories/decorators.
    implementation(libs.dagger.core)
    implementation(libs.javax.inject)
    ksp(libs.dagger.compiler)

    testImplementation(project(":testing"))
    testImplementation(libs.junit)
    testImplementation(libs.mockk)
    testImplementation(libs.truth)
    testImplementation(libs.turbine)
    testImplementation(libs.kotlinx.coroutines.test)
}
