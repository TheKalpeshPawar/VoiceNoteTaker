pluginManagement {
    includeBuild("build-logic")
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

rootProject.name = "Recap"
include(":app")
include(":core:common")
include(":core:model")
include(":core:ui")
include(":core:designsystem")
include(":core:network")
include(":core:data")
include(":core:database")
include(":core:datastore")
include(":core:testing")
include(":core:recording")
include(":core:notifications")
include(":core:playback")

include(":sync:work")

include(":feature:voicenotes:api")
include(":feature:voicenotes:impl")
include(":feature:note:api")
include(":feature:note:impl")
include(":feature:todo:impl")
include(":feature:onboarding:api")
include(":feature:onboarding:impl")
include(":feature:settings:api")
include(":feature:settings:impl")