plugins {
    alias(libs.plugins.recap.android.library)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.recap.hilt)
}

val geminiBaseUrl = providers
    .gradleProperty("recap.geminiBaseUrl")
    .getOrElse("https://generativelanguage.googleapis.com/")

android {
    namespace = "com.thekalpeshpawar.recap.core.network"

    buildFeatures {
        buildConfig = true
    }

    defaultConfig {
        buildConfigField("String", "GEMINI_BASE_URL", "\"$geminiBaseUrl\"")
    }

    testOptions {
        unitTests {
            isReturnDefaultValues = true
        }
    }

}

dependencies {

    implementation(projects.core.common)
    implementation(libs.retrofit.core)
    implementation(libs.retrofit.kotlin.serialization)
    implementation(libs.okhttp.logging)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.okhttp.mockwebserver)
}

