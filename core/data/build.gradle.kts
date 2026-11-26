plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.ksp)
}

android {
    namespace = "app.critters.data"
}

dependencies {
    api(project(":core:sim"))
    api(libs.coroutines.android)
    api(libs.datastore.preferences)
    api(libs.room.runtime)
    api(libs.room.ktx)
    ksp(libs.room.compiler)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    testImplementation(kotlin("test-junit"))
    testImplementation(libs.junit)
    testImplementation("org.json:json:20240303")
    testImplementation(libs.coroutines.test)
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}
