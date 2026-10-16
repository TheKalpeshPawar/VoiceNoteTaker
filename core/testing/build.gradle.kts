plugins {
    alias(libs.plugins.recap.android.library)
}


android {
    namespace = "com.thekalpeshpawar.recap.core.testing"
}

dependencies {
    api(libs.junit)
    api(libs.kotlin.test)
    api(libs.kotlinx.coroutines.test)
    api(libs.truth)
}