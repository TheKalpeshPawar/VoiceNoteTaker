plugins {
    alias(libs.plugins.recap.android.library)
    alias(libs.plugins.recap.android.library.compose)
}


android {
    namespace = "com.thekalpeshpawar.recap.core.designsystem"
}

dependencies {
    api(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui.text.google.fonts)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)

}