plugins {
    alias(libs.plugins.recap.hilt)
    alias(libs.plugins.recap.android.library)
}

android {
    namespace = "com.thekalpeshpawar.recap.core.playback"
}

dependencies {
    implementation(projects.core.common)
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.kotlinx.coroutines.core)

    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.kotlin.test)
}
