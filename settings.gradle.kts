pluginManagement {
    repositories {
        gradlePluginPortal()
        google()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        mavenLocal()
        maven("https://github.com/Suwayomi/Suwayomi-Server/raw/android-jar/") {
            content {
                includeModule("com.github.Suwayomi", "android-jar")
            }
        }
        maven("https://jitpack.io")
    }
}

rootProject.name = "DoudouFlixMobile"

include(":library")
project(":library").projectDir = file("android-reference/library")
