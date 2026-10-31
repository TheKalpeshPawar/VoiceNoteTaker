plugins {
    alias(libs.plugins.recap.android.library)
    alias(libs.plugins.recap.hilt)
}

android {
    namespace = "com.thekalpeshpawar.recap.core.notifications"
}

dependencies {
    implementation(libs.androidx.core.ktx)
}