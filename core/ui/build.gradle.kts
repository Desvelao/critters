plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "app.critters.ui"

    buildFeatures { compose = true }
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.bundles.compose)
    debugImplementation(libs.compose.ui.tooling)
    api(project(":core:sim"))
    api(project(":core:creatures"))
    testImplementation(libs.junit)
    testImplementation(libs.coroutines.test)
}
