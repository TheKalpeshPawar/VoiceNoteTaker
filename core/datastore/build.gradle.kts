plugins {
    alias(libs.plugins.recap.android.library)
    alias(libs.plugins.recap.hilt)
    alias(libs.plugins.protobuf)
}


android {
    namespace = "com.thekalpeshpawar.recap.core.datastore"
}

dependencies {
    implementation(libs.protobuf.kotlin.lite)
}