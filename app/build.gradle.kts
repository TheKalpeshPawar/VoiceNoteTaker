plugins {
    alias(libs.plugins.recap.android.application)
    alias(libs.plugins.recap.android.application.compose)
    alias(libs.plugins.recap.hilt)
}

android {
    namespace = "com.thekalpeshpawar.recap"

    defaultConfig {
        applicationId = "com.thekalpeshpawar.recap"
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
}

dependencies {
    implementation(projects.core.designsystem)
    implementation(projects.core.recording)
    implementation(projects.core.common)

    implementation(projects.feature.voicenotes.api)
    implementation(projects.feature.voicenotes.impl)

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    implementation(libs.androidx.navigation.compose)
}
