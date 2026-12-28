plugins {
    alias(libs.plugins.recap.android.library)
    alias(libs.plugins.recap.hilt)
}

android {
    namespace = "com.thekalpeshpawar.recap.core.data"
}

dependencies {
    implementation(projects.core.database)
    implementation(projects.core.common)
    implementation(projects.core.datastore)
    implementation(projects.core.network)

    api(projects.core.model)

    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.kotlin.test)
    testImplementation(libs.mockito.kotlin)

    androidTestImplementation(libs.room.runtime)
    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.kotlin.test)
}
