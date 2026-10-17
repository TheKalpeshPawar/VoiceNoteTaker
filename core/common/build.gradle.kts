plugins {
    alias(libs.plugins.recap.jvm.library)
    alias(libs.plugins.recap.hilt)
}

dependencies {
    implementation(libs.kotlinx.coroutines.core)

    testImplementation(libs.kotlinx.coroutines.test)
}