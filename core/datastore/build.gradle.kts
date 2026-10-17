plugins {
    alias(libs.plugins.recap.android.library)
    alias(libs.plugins.recap.hilt)
    alias(libs.plugins.protobuf)
}


android {
    namespace = "com.thekalpeshpawar.recap.core.datastore"
}

protobuf {
    protoc {
        artifact = libs.protobuf.protoc.get().toString()
    }
    generateProtoTasks {
        all().forEach { task ->
            task.builtins {
                register("java") {
                    option("lite")
                }
                register("kotlin") {
                    option("lite")
                }
            }
        }
    }
}

dependencies {
    implementation(projects.core.common)

    implementation(libs.androidx.dataStore)
    implementation(libs.protobuf.kotlin.lite)
}