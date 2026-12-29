plugins {
    alias(libs.plugins.recap.android.feature.impl)
    alias(libs.plugins.recap.android.library.compose)
    alias(libs.plugins.roborazzi)
}

android {
    namespace = "com.thekalpeshpawar.recap.feature.settings.impl"
    testOptions.unitTests {
        isIncludeAndroidResources = true
        all {
            it.jvmArgs(
                "--add-opens=java.base/java.io=ALL-UNNAMED",
                "--add-exports=java.base/jdk.internal.access=ALL-UNNAMED",
            )
        }
    }
}

dependencies {
    implementation(projects.feature.settings.api)
    implementation(projects.core.data)
    implementation(projects.core.common)

    implementation(libs.androidx.compose.material.iconsExtended)
    implementation(libs.aboutlibraries.compose.m3)

    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.kotlin.test)
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi)
    testImplementation(libs.androidx.compose.ui.test.junit4)

    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.compose.ui.test.junit4.accessibility)
    androidTestImplementation(libs.androidx.test.runner)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
