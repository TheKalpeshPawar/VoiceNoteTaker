plugins {
    alias(libs.plugins.recap.android.library)
    alias(libs.plugins.recap.android.room)
    alias(libs.plugins.recap.hilt)
}


android {
    namespace = "com.thekalpeshpawar.recap.core.database"
}

dependencies {
    api(projects.core.model)

    androidTestImplementation(libs.room.testing)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.kotlin.test)
}