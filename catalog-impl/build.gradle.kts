// :catalog-impl — the ONE Product adapter. Implements :catalog-api ports on top of
// :network-api (HTTP) and :storage-api (cache).
//
// Week 5 refactor: no Dagger. The `CatalogModule` moved to :catalog-plugin; this module
// holds only the concrete adapter classes (ProductRepository, FavoriteRepository, the
// decorator chain, DTOs, mappers). That's the "pure adapter" outcome the Hexagonal &
// Plugin Architecture doc calls for.
//
// Rule to enforce with every review: nothing in :catalog-impl may `import android.*` and
// nothing here may `import dagger.*` or `import javax.inject.*`.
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

    testImplementation(project(":testing"))
    testImplementation(libs.junit)
    testImplementation(libs.mockk)
    testImplementation(libs.truth)
    testImplementation(libs.turbine)
    testImplementation(libs.kotlinx.coroutines.test)
}
