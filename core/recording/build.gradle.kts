plugins {
    alias(libs.plugins.recap.android.library)
    alias(libs.plugins.recap.hilt)
}

android {
    namespace = "com.thekalpeshpawar.recap.core.recording"

    buildFeatures {
        buildConfig = true
    }
}

dependencies {
    implementation(projects.core.common)
    implementation(projects.core.notifications)
    implementation(projects.core.data)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.androidx.core.ktx)

    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.kotlin.test)
}