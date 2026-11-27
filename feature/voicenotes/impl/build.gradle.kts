plugins {
    alias(libs.plugins.recap.android.feature.impl)
    alias(libs.plugins.recap.android.library.compose)
}

android {
    namespace = "com.thekalpeshpawar.recap.feature.voicenotes.impl"
}

dependencies {
    implementation(projects.feature.voicenotes.api)
    implementation(projects.core.recording)
    implementation(projects.core.playback)
    implementation(projects.core.data)

    implementation(libs.androidx.activity.compose)

    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.runner)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
