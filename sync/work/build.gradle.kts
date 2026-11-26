plugins {
    alias(libs.plugins.recap.android.library)
    alias(libs.plugins.recap.hilt)
}

android {
    namespace = "com.thekalpeshpawar.recap.sync.work"
}

dependencies {
    implementation(projects.core.data)

    implementation(libs.androidx.work.ktx)
    implementation(libs.hilt.ext.work)

    androidTestImplementation(libs.androidx.work.testing)
}
