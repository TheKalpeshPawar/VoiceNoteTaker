plugins {
    alias(libs.plugins.recap.android.feature.impl)
    alias(libs.plugins.recap.android.library.compose)
}

android {
    namespace = "com.thekalpeshpawar.recap.feature.onboarding.impl"
}

dependencies {
    implementation(projects.feature.onboarding.api)
    implementation(projects.core.data)
    implementation(projects.core.common)

    implementation(libs.androidx.compose.material.iconsExtended)

    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.kotlin.test)

    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.compose.ui.test.junit4.accessibility)
    androidTestImplementation(libs.androidx.test.runner)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
