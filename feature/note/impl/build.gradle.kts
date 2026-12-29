plugins {
    alias(libs.plugins.recap.android.feature.impl)
    alias(libs.plugins.recap.android.library.compose)
    alias(libs.plugins.roborazzi)
}

android {
    namespace = "com.thekalpeshpawar.recap.feature.note.impl"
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
    implementation(projects.feature.note.api)
    implementation(projects.core.data)
    implementation(projects.core.common)
    implementation(projects.core.playback)

    implementation(libs.androidx.compose.material.iconsExtended)

    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.kotlin.test)
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi)
    testImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    androidTestImplementation(projects.core.database)
    androidTestImplementation(projects.sync.work)
    androidTestImplementation(libs.room.runtime)
    androidTestImplementation(libs.androidx.work.testing)
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.compose.ui.test.junit4.accessibility)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.kotlin.test)
}
