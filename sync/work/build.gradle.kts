plugins {
    alias(libs.plugins.recap.android.library)
    alias(libs.plugins.recap.hilt)
}

android {
    namespace = "com.thekalpeshpawar.recap.sync.work"
}

dependencies {
    implementation(projects.core.data)
    implementation(projects.core.model)
    implementation(projects.core.common)
    implementation(projects.core.network)
    implementation(projects.core.notifications)

    implementation(libs.androidx.work.ktx)
    implementation(libs.hilt.ext.work)
    ksp(libs.hilt.ext.compiler)

    implementation(libs.kotlinx.serialization.json)

    androidTestImplementation(libs.androidx.work.testing)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.kotlin.test)
}
