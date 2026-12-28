plugins {
    alias(libs.plugins.recap.android.library)
    alias(libs.plugins.recap.android.library.compose)
}

android {
    namespace = "com.thekalpeshpawar.recap.core.ui"
}

dependencies {
    api(projects.core.model)
    api(projects.core.designsystem)

    implementation(libs.androidx.lifecycle.runtimeCompose)
    implementation(libs.androidx.compose.material.iconsExtended)
}
