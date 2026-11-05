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
    implementation(libs.androidx.activity.compose)
}
