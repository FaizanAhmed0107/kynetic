pluginManagement {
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
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "Kynetic"
include(":app")
include(":core:common")
include(":core:model")
include(":core:domain")
include(":core:database")
include(":core:data")
include(":core:dataio")
include(":core:designsystem")
include(":visualization:anatomy3d")
